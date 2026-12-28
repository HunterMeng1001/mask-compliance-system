package com.sangtang.mask.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sangtang.mask.config.BoxProperties;
import com.sangtang.mask.dto.AlertVO;
import com.sangtang.mask.dto.R;
import com.sangtang.mask.mapper.AlertMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/** 口罩违规告警（露鼻 mask_level=1 / 未佩戴 mask_level=2），由 mask_check 触发器自动写入 mask_alert */
@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertMapper alertMapper;
    private final BoxProperties props;

    /** 告警分页：?pageNum=1&pageSize=10&handled=0&maskLevel=2 */
    @GetMapping
    public R<Map<String, Object>> page(@RequestParam(defaultValue = "1") int pageNum,
                                       @RequestParam(defaultValue = "10") int pageSize,
                                       @RequestParam(required = false) Integer handled,
                                       @RequestParam(required = false) Integer maskLevel) {
        IPage<AlertVO> page = alertMapper.pageAlerts(new Page<AlertVO>(pageNum, pageSize), handled, maskLevel);
        page.getRecords().forEach(v -> v.setSnapUrl(props.snapUrl(v.getSnapPath())));
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("total", page.getTotal());
        data.put("records", page.getRecords());
        return R.ok(data);
    }

    /** 未处理告警汇总：总数 + 露鼻 + 未佩戴 */
    @GetMapping("/summary")
    public R<Map<String, Object>> summary() {
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("unhandled", alertMapper.countUnhandled());
        data.put("nose", alertMapper.countUnhandledByLevel(1));
        data.put("none", alertMapper.countUnhandledByLevel(2));
        return R.ok(data);
    }

    /** 标记告警已处理：?note=已提醒 */
    @PostMapping("/{alertId}/handle")
    public R<Integer> handle(@PathVariable("alertId") Long alertId,
                             @RequestParam(required = false) String note) {
        return R.ok(alertMapper.handle(alertId, note));
    }
}