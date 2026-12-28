package com.sangtang.mask.service;

import com.sangtang.mask.config.BoxProperties;
import com.sangtang.mask.entity.CaptureRecord;
import com.sangtang.mask.mapper.CaptureRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * 盒子 774 布控结果推送处理：json.data 入库 + snap / snap_frame 图片落盘。
 * 774 里 obj_label=1 是人脸抓拍（带口罩判定），obj_label=2 是人体抓拍（带帽型/上装颜色）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PushReceiverService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final CaptureSyncService syncService;
    private final CaptureRecordMapper recordMapper;
    private final BoxProperties props;

    @SuppressWarnings("unchecked")
    public void save(Map<String, Object> payload, MultipartFile snap, MultipartFile snapFrame, MultipartFile img) throws IOException {
        Map<String, Object> data = (Map<String, Object>) payload.get("data");
        if (data == null) {
            log.warn("[774 推送] 缺少 data 字段，已忽略");
            return;
        }
        CaptureRecord e = syncService.toEntity(data, "PUSH");
        if (e.getSnapId() == null) {
            e.setSnapId("push_" + System.currentTimeMillis());
        }
        saveFile(snap, e.getSnapId() + "_snap.jpg");
        saveFile(snapFrame, e.getSnapId() + "_frame.jpg");
        int n = recordMapper.insertIgnore(e);

        boolean body = e.getObjLabel() != null && e.getObjLabel() == 2;
        String kind = body ? "人体" : "人脸";
        String time = e.getTriggerTime() == null ? "-" : e.getTriggerTime().format(TIME_FMT);

        if (n == 0) {
            log.info("[774 {}抓拍] snap_id={} 已存在，忽略重复推送（抓拍时间 {}）", kind, e.getSnapId(), time);
            return;
        }

        if (body) {
            log.info("[774 人体抓拍] 已入库 snap_id={} | 帽型={} 上装颜色={} 性别={} 年龄组={} | 抓拍时间={}",
                    e.getSnapId(), safe(e.getCapStyle()), safe(e.getCoatColor()),
                    safe(e.getGenderCode()), safe(e.getAgeGroup()), time);
            return;
        }

        Integer level = maskLevel(e.getRespirator());
        String maskText = maskText(e.getRespirator());
        log.info("[774 人脸抓拍] 已入库 snap_id={} | 口罩={}({}) 等级={} | 身份={} 相似度={}/{} 活体={} | 性别={} 年龄组={} 帽型={} | 抓拍时间={}",
                e.getSnapId(), maskText, safe(e.getRespirator()), level == null ? "-" : level,
                identityText(e), safe(e.getSimilarity()), safe(e.getThreshold()), aliveText(e.getAliveType()),
                safe(e.getGenderCode()), safe(e.getAgeGroup()), safe(e.getCapStyle()), time);
        if (level != null && (level == 1 || level == 2)) {
            log.warn("[774 口罩告警] 检测到{}，已自动生成未处理告警：snap_id={}，抓拍时间={}",
                    maskText, e.getSnapId(), time);
        }
        // 人像告警：黑名单 / 陌生人库 / 非活体（由触发器 trg_record_person_alert 写入 person_alert）
        if ((e.getIdentityType() != null && e.getIdentityType() == 2)
                || (e.getAlarmType() != null && (e.getAlarmType() == 2 || e.getAlarmType() == 3))
                || (e.getAliveType() != null && e.getAliveType() == 1)) {
            log.warn("[774 人像告警] 检测到{}，已自动生成人像告警：snap_id={}，相似度={}/{}，活体={}",
                    identityText(e), e.getSnapId(), safe(e.getSimilarity()), safe(e.getThreshold()), aliveText(e.getAliveType()));
        }
    }

    /** identity_type：1白名单命中 2黑名单告警 0陌生人 → 中文描述（带姓名） */
    private String identityText(CaptureRecord e) {
        Integer t = e.getIdentityType();
        if (t == null) {
            return "未识别";
        }
        if (t == 1) {
            return "白名单命中(" + safe(e.getPersonName()) + ")";
        }
        if (t == 2) {
            return "黑名单告警(" + safe(e.getPersonName()) + ")";
        }
        return "陌生人/未命中";
    }

    /** alive_type：1非活体 2活体 */
    private String aliveText(Integer aliveType) {
        if (aliveType == null) {
            return "未识别";
        }
        return aliveType == 1 ? "非活体" : (aliveType == 2 ? "活体" : "未知");
    }

    /** st_respirator 枚举 → 中文描述 */
    private String maskText(String respirator) {
        if (respirator == null) {
            return "未识别";
        }
        if ("st_respirator_full".equals(respirator)) {
            return "规范佩戴";
        }
        if ("st_respirator_nose".equals(respirator)) {
            return "露鼻";
        }
        if ("st_respirator_mouth".equals(respirator)) {
            return "未佩戴";
        }
        return "未知";
    }

    /** st_respirator 枚举 → 等级（0合规 1露鼻 2未戴），与 fn_mask_level 保持一致 */
    private Integer maskLevel(String respirator) {
        if ("st_respirator_full".equals(respirator)) {
            return 0;
        }
        if ("st_respirator_nose".equals(respirator)) {
            return 1;
        }
        if ("st_respirator_mouth".equals(respirator)) {
            return 2;
        }
        return null;
    }

    private String safe(Object v) {
        return v == null ? "-" : String.valueOf(v);
    }

    private void saveFile(MultipartFile file, String name) throws IOException {
        if (file == null || file.isEmpty()) {
            return;
        }
        Path dir = Paths.get(props.getUploadDir(), LocalDate.now().toString()).toAbsolutePath();
        Files.createDirectories(dir);
        file.transferTo(dir.resolve(name).toFile());
    }
}