package com.sangtang.mask.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sangtang.mask.config.BoxProperties;
import com.sangtang.mask.dto.CaptureQuery;
import com.sangtang.mask.dto.CaptureVO;
import com.sangtang.mask.dto.R;
import com.sangtang.mask.entity.CaptureRecord;
import com.sangtang.mask.mapper.CaptureRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

/**
 * 抓拍记录接口：分页列表、单条详情、抓拍图片（供 Vue 列表页 / 详情弹窗调用）。
 */
@Slf4j
@RestController
@RequestMapping("/api/captures")
@RequiredArgsConstructor
public class CaptureController {

    private final CaptureRecordMapper recordMapper;
    private final BoxProperties props;

    /** 抓拍记录分页：?pageNum=1&pageSize=10&maskLevel=&channel=&startTime=&endTime=（maskLevel 0合规 1露鼻 2未戴） */
    @GetMapping
    public R<Map<String, Object>> page(CaptureQuery q) {
        Page<CaptureVO> page = new Page<>(q.getPageNum(), q.getPageSize());
        IPage<CaptureVO> result = recordMapper.selectCapturePage(page, q);
        // 每条记录拼上盒子图片地址（兜底用），同时返回后端图片接口 /api/captures/{recordId}/image
        result.getRecords().forEach(v -> v.setSnapUrl(props.snapUrl(v.getSnapPath())));
        Map<String, Object> data = new HashMap<>();
        data.put("total", result.getTotal());
        data.put("records", result.getRecords());
        return R.ok(data);
    }

    /** 单条详情（含 raw_json 原始报文）：/api/captures/{recordId} */
    @GetMapping("/{id}")
    public R<CaptureRecord> detail(@PathVariable("id") Long id) {
        return R.ok(recordMapper.selectById(id));
    }

    /**
     * 抓拍小图：优先返回后端 uploads 里 774 推送时落盘的本地图片（盒子离线也能看）；
     * 本地没有则 302 跳到盒子 /ws/{snap_path}。
     */
    @GetMapping("/{id}/image")
    public ResponseEntity<Resource> image(@PathVariable("id") Long id) {
        return serveImage(id, "_snap.jpg");
    }

    /** 场景大图（774 推送里的 snap_frame）：同样优先本地 uploads，否则 302 到盒子 */
    @GetMapping("/{id}/frame")
    public ResponseEntity<Resource> frame(@PathVariable("id") Long id) {
        return serveImage(id, "_frame.jpg");
    }

    private ResponseEntity<Resource> serveImage(Long id, String suffix) {
        CaptureRecord rec = recordMapper.selectById(id);
        if (rec == null) {
            return ResponseEntity.notFound().build();
        }
        // 1) 本地 uploads 找 {snap_id}_snap.jpg / {snap_id}_frame.jpg（按接收日期分目录，最多向下找 2 层）
        java.io.File local = findLocalImage(rec.getSnapId(), suffix);
        if (local != null) {
            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_JPEG)
                    .header(HttpHeaders.CACHE_CONTROL, "max-age=3600")
                    .body(new FileSystemResource(local));
        }
        // 2) 本地没有 → 重定向到盒子图片服务
        String url = props.snapUrl(rec.getSnapPath());
        if (url == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(url)).build();
    }

    private java.io.File findLocalImage(String snapId, String suffix) {
        if (snapId == null) {
            return null;
        }
        Path root = Paths.get(props.getUploadDir()).toAbsolutePath().normalize();
        if (!Files.isDirectory(root)) {
            return null;
        }
        String name = snapId + suffix;
        try (Stream<Path> stream = Files.walk(root, 2)) {
            return stream.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().equals(name))
                    .findFirst()
                    .map(Path::toFile)
                    .orElse(null);
        } catch (IOException e) {
            log.warn("查找本地抓拍图片失败: {}", e.getMessage());
            return null;
        }
    }
}