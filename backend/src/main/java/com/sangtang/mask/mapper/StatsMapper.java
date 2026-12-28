package com.sangtang.mask.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface StatsMapper {

    /** 某日汇总：总数 / 合规 / 露鼻 / 未戴 / 合规率 */
    @Select("SELECT COUNT(*) AS total, "
            + "COALESCE(SUM(m.mask_level = 0), 0) AS mask_ok, "
            + "COALESCE(SUM(m.mask_level = 1), 0) AS mask_bad, "
            + "COALESCE(SUM(m.mask_level = 2), 0) AS mask_none, "
            + "ROUND(100 * COALESCE(SUM(m.mask_level = 0), 0) / NULLIF(COUNT(*), 0), 2) AS compliance_rate "
            + "FROM capture_record r LEFT JOIN mask_check m ON m.record_id = r.record_id "
            + "WHERE DATE(r.trigger_time) = #{date}")
    Map<String, Object> summaryByDate(@Param("date") String date);

    /** 按日通道统计（视图 v_daily_mask_stat） */
    @Select("<script>"
            + "SELECT stat_date, channel_id, total, mask_ok, mask_bad, mask_none, compliance_rate "
            + "FROM v_daily_mask_stat WHERE 1 = 1 "
            + "<if test='startDate != null and startDate != \"\"'> AND stat_date &gt;= #{startDate} </if>"
            + "<if test='endDate != null and endDate != \"\"'> AND stat_date &lt;= #{endDate} </if>"
            + "ORDER BY stat_date DESC"
            + "</script>")
    List<Map<String, Object>> dailyStats(@Param("startDate") String startDate, @Param("endDate") String endDate);

    /** 帽型分布（视图 v_cap_distribution，穿搭模块用） */
    @Select("SELECT cap_style AS capStyle, cap_color AS capColor, cnt FROM v_cap_distribution ORDER BY cnt DESC")
    List<Map<String, Object>> capDistribution();

    /** 近 N 天趋势：按 stat_daily 汇总 */
    @Select("SELECT stat_date, SUM(total) AS total, SUM(mask_ok) AS mask_ok, SUM(mask_bad) AS mask_bad, "
            + "SUM(mask_none) AS mask_none, ROUND(100 * SUM(mask_ok) / NULLIF(SUM(total), 0), 2) AS compliance_rate "
            + "FROM stat_daily WHERE stat_date >= #{startDate} GROUP BY stat_date ORDER BY stat_date")
    List<Map<String, Object>> trend(@Param("startDate") String startDate);

    /** 某日按小时统计（哪个时段未佩戴最多） */
    @Select("SELECT HOUR(r.trigger_time) AS hour, COUNT(*) AS total, "
            + "COALESCE(SUM(m.mask_level = 0), 0) AS mask_ok, "
            + "COALESCE(SUM(m.mask_level = 1), 0) AS mask_bad, "
            + "COALESCE(SUM(m.mask_level = 2), 0) AS mask_none "
            + "FROM capture_record r LEFT JOIN mask_check m ON m.record_id = r.record_id "
            + "WHERE DATE(r.trigger_time) = #{date} GROUP BY HOUR(r.trigger_time) ORDER BY hour")
    List<Map<String, Object>> hourly(@Param("date") String date);

    /** 人群画像：按字段分组统计（field 由 Controller 白名单限定，避免注入） */
    @Select("<script>"
            + "SELECT COALESCE(${field}, 'unknown') AS label, COUNT(*) AS cnt FROM capture_record "
            + "<where>"
            + "<if test='start != null and start != \"\"'> trigger_time &gt;= #{start} </if>"
            + "<if test='end != null and end != \"\"'> AND trigger_time &lt;= #{end} </if>"
            + "</where>"
            + "GROUP BY ${field} ORDER BY cnt DESC"
            + "</script>")
    List<Map<String, Object>> groupByField(@Param("field") String field,
                                           @Param("start") String start,
                                           @Param("end") String end);
}