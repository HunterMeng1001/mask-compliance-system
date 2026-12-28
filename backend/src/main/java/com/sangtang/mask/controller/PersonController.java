package com.sangtang.mask.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sangtang.mask.config.BoxProperties;
import com.sangtang.mask.dto.PersonAlertVO;
import com.sangtang.mask.dto.R;
import com.sangtang.mask.mapper.PersonMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * 人像识别接口：白名单命中 / 陌生人 / 黑名单 / 活体统计，及人像告警（黑名单、陌生人库、非活体）。
 */
@RestController
@RequestMapping("/api/persons")
@RequiredArgsConstructor
public class PersonController {

    private final PersonMapper personMapper;
    private final BoxProperties props;

    /**
     * 人像识别汇总（默认今天，?date=2026-12-23 可指定）：
     * overview: total_face / whitelist_hit / blacklist_hit / stranger_cnt / live_cnt / non_live_cnt / stranger_alarm
     * persons : 白名单命中人员排行（person_name / hit_cnt / max_similarity）
     * unhandledAlerts: 未处理人像告警数
     */
    @GetMapping("/summary")
    public R<Map<String, Object>> summary(@RequestParam(required = false) String date) {
        String d = (date == null || date.trim().isEmpty()) ? LocalDate.now().toString() : date;
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("overview", personMapper.summaryByDate(d));
        data.put("persons", personMapper.personHits(d));
        data.put("unhandledAlerts", personMapper.countUnhandled());
        return R.ok(data);
    }

    /** 人像告警分页：?pageNum=1&pageSize=10&handled=0&alertType=（1黑名单 2陌生人库 3非活体） */
    @GetMapping("/alerts")
    public R<Map<String, Object>> alerts(@RequestParam(defaultValue = "1") int pageNum,
                                         @RequestParam(defaultValue = "10") int pageSize,
                                         @RequestParam(required = false) Integer handled,
                                         @RequestParam(required = false) Integer alertType) {
        IPage<PersonAlertVO> page = personMapper.pageAlerts(new Page<PersonAlertVO>(pageNum, pageSize), handled, alertType);
        // 补上抓拍图片地址
        page.getRecords().forEach(v -> v.setSnapUrl(props.snapUrl(v.getSnapPath())));
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("total", page.getTotal());
        data.put("records", page.getRecords());
        return R.ok(data);
    }

    /** 人像告警未处理汇总：黑名单 / 陌生人库 / 非活体 */
    @GetMapping("/alerts/summary")
    public R<Map<String, Object>> alertSummary() {
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("unhandled", personMapper.countUnhandled());
        data.put("blacklist", personMapper.countUnhandledByType(1));
        data.put("stranger", personMapper.countUnhandledByType(2));
        data.put("nonLive", personMapper.countUnhandledByType(3));
        return R.ok(data);
    }

    /** 标记人像告警已处理：POST /api/persons/alerts/{alertId}/handle?note=已核实 */
    @PostMapping("/alerts/{alertId}/handle")
    public R<Integer> handle(@PathVariable("alertId") Long alertId,
                             @RequestParam(required = false) String note) {
        return R.ok(personMapper.handle(alertId, note));
    }
}