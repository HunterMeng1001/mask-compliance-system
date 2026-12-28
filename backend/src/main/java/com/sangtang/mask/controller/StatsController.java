package com.sangtang.mask.controller;

import com.sangtang.mask.dto.R;
import com.sangtang.mask.mapper.StatsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsMapper statsMapper;

    /** 今日/指定日汇总：?date=2026-12-23 */
    @GetMapping("/summary")
    public R<Map<String, Object>> summary(@RequestParam(required = false) String date) {
        String d = (date == null || date.trim().isEmpty()) ? LocalDate.now().toString() : date;
        return R.ok(statsMapper.summaryByDate(d));
    }

    /** 按日统计列表：?startDate=&endDate= */
    @GetMapping("/daily")
    public R<List<Map<String, Object>>> daily(@RequestParam(required = false) String startDate,
                                              @RequestParam(required = false) String endDate) {
        return R.ok(statsMapper.dailyStats(startDate, endDate));
    }

    /** 帽型分布（穿搭模块用） */
    @GetMapping("/cap-distribution")
    public R<List<Map<String, Object>>> capDistribution() {
        return R.ok(statsMapper.capDistribution());
    }

    /** 近 N 天趋势：?days=7（默认 7，最大 90） */
    @GetMapping("/trend")
    public R<List<Map<String, Object>>> trend(@RequestParam(defaultValue = "7") int days) {
        int d = Math.max(1, Math.min(days, 90));
        String start = LocalDate.now().minusDays(d - 1).toString();
        return R.ok(statsMapper.trend(start));
    }

    /** 某日按小时分布（默认今天）：?date=2026-12-23 */
    @GetMapping("/hourly")
    public R<List<Map<String, Object>>> hourly(@RequestParam(required = false) String date) {
        String d = (date == null || date.trim().isEmpty()) ? LocalDate.now().toString() : date;
        return R.ok(statsMapper.hourly(d));
    }

    /** 人群画像：性别 / 年龄段 / 表情分布；?date= 可选（不传则统计全部） */
    @GetMapping("/profile")
    public R<Map<String, Object>> profile(@RequestParam(required = false) String date) {
        String start = null;
        String end = null;
        if (date != null && !date.trim().isEmpty()) {
            start = date + " 00:00:00";
            end = date + " 23:59:59";
        }
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("gender", statsMapper.groupByField("gender_code", start, end));
        data.put("age", statsMapper.groupByField("age_group", start, end));
        data.put("expression", statsMapper.groupByField("st_expression", start, end));
        return R.ok(data);
    }
}