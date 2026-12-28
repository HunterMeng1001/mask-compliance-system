package com.sangtang.mask.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sangtang.mask.dto.PersonAlertVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

/**
 * 人像识别 Mapper：白名单命中/陌生人/活体统计 + 人像告警（person_alert）查询与处理。
 */
@Mapper
public interface PersonMapper {

    /**
     * 某日人脸抓拍汇总（仅 obj_label=1）：
     * 总人脸数、白名单命中、黑名单告警、陌生人（未命中）、活体/非活体、陌生人库告警数。
     */
    @Select("SELECT COUNT(*) AS total_face, "
            + "COALESCE(SUM(identity_type = 1), 0) AS whitelist_hit, "
            + "COALESCE(SUM(identity_type = 2), 0) AS blacklist_hit, "
            + "COALESCE(SUM(identity_type = 0), 0) AS stranger_cnt, "
            + "COALESCE(SUM(alive_type = 2), 0) AS live_cnt, "
            + "COALESCE(SUM(alive_type = 1), 0) AS non_live_cnt, "
            + "COALESCE(SUM(alarm_type IN (2, 3)), 0) AS stranger_alarm "
            + "FROM capture_record WHERE obj_label = 1 AND DATE(trigger_time) = #{date}")
    Map<String, Object> summaryByDate(@Param("date") String date);

    /** 某日白名单命中人员排行：姓名 / 次数 / 最高相似度 */
    @Select("SELECT person_name, COUNT(*) AS hit_cnt, MAX(similarity) AS max_similarity "
            + "FROM capture_record WHERE obj_label = 1 AND identity_type = 1 AND person_name IS NOT NULL "
            + "AND DATE(trigger_time) = #{date} GROUP BY person_name ORDER BY hit_cnt DESC")
    List<Map<String, Object>> personHits(@Param("date") String date);

    /** 人像告警分页：联抓拍记录带出人员/相似度/活体/图片等字段 */
    @Select("<script>"
            + "SELECT p.alert_id, p.record_id, p.alert_type, p.alert_time, p.handled, p.handle_time, p.handle_note, "
            + "r.snap_path, r.trigger_time, r.person_name, r.person_gender, r.person_age, r.alive_type, "
            + "r.identity_type, r.alarm_type, r.lib_name, r.lib_type, r.similarity, r.threshold "
            + "FROM person_alert p JOIN capture_record r ON r.record_id = p.record_id "
            + "<where>"
            + "<if test='handled != null'> p.handled = #{handled} </if>"
            + "<if test='alertType != null'> AND p.alert_type = #{alertType} </if>"
            + "</where>"
            + "ORDER BY p.alert_time DESC, p.alert_id DESC"
            + "</script>")
    IPage<PersonAlertVO> pageAlerts(Page<PersonAlertVO> page,
                                    @Param("handled") Integer handled,
                                    @Param("alertType") Integer alertType);

    /** 未处理人像告警总数 */
    @Select("SELECT COUNT(*) FROM person_alert WHERE handled = 0")
    long countUnhandled();

    /** 未处理人像告警按类型计数（1黑名单 2陌生人库 3非活体） */
    @Select("SELECT COUNT(*) FROM person_alert WHERE handled = 0 AND alert_type = #{alertType}")
    long countUnhandledByType(@Param("alertType") int alertType);

    /** 处理人像告警：未处理(0) → 已处理(1) */
    @Update("UPDATE person_alert SET handled = 1, handle_time = NOW(), handle_note = #{note} "
            + "WHERE alert_id = #{alertId} AND handled = 0")
    int handle(@Param("alertId") long alertId, @Param("note") String note);
}