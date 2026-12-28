package com.sangtang.mask.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sangtang.mask.dto.OutfitVO;
import com.sangtang.mask.dto.R;
import com.sangtang.mask.mapper.AdviceMapper;
import com.sangtang.mask.service.OutfitService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/outfit")
@RequiredArgsConstructor
public class OutfitController {

    private final OutfitService outfitService;
    private final AdviceMapper adviceMapper;

    /** 单条抓拍的穿搭建议：没有则按规则生成并返回 */
    @GetMapping("/{recordId}")
    public R<OutfitVO> get(@PathVariable("recordId") Long recordId) {
        OutfitVO vo = outfitService.generate(recordId);
        if (vo == null) {
            return R.fail("抓拍记录不存在: " + recordId);
        }
        return R.ok(vo);
    }

    /** 穿搭建议分页列表 */
    @GetMapping("/list")
    public R<Map<String, Object>> list(@RequestParam(defaultValue = "1") int pageNum,
                                       @RequestParam(defaultValue = "10") int pageSize) {
        IPage<OutfitVO> page = adviceMapper.pageAdvice(new Page<OutfitVO>(pageNum, pageSize));
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("total", page.getTotal());
        data.put("records", page.getRecords());
        return R.ok(data);
    }

    /** 一键为所有还没有穿搭建议的抓拍记录生成建议 */
    @PostMapping("/generate")
    public R<Integer> generateAll() {
        return R.ok(outfitService.generateAll());
    }
}