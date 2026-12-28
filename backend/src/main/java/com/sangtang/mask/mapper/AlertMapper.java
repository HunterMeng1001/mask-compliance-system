package com.sangtang.mask.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sangtang.mask.dto.AlertVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 口罩违规告警 Mapper（mask_alert 表：记录由 mask_check 触发器自动写入，这里负责查询与处理）。
 */
@Mapper
public interface AlertMapper {

    /**
     * 告警分页：联抓拍记录带出抓拍图/时间/通道，联 mask_check 带出提示文案。
     * handled 可空（0 未处理 / 1 已处理），maskLevel 可空（1 露鼻 / 2 未佩戴）。
     */
    @Select("<script>"
            + "SELECT a.alert_id, a.record_id, r.channel, r.camera_name, r.snap_path, r.trigger_time, r.respirator, "
            + "a.mask_level, m.suggestion, a.alert_time, a.handled, a.handle_time, a.handle_note "
            + "FROM mask_alert a "
            + "JOIN capture_record r ON r.record_id = a.record_id "
            + "LEFT JOIN mask_check m ON m.record_id = a.record_id "
            + "<where>"
            + "<if test='handled != null'> a.handled = #{handled} </if>"
            + "<if test='maskLevel != null'> AND a.mask_level = #{maskLevel} </if>"
            + "</where>"
            + "ORDER BY a.alert_time DESC, a.alert_id DESC"
            + "</script>")
    IPage<AlertVO> pageAlerts(Page<AlertVO> page,
                              @Param("handled") Integer handled,
                              @Param("maskLevel") Integer maskLevel);

    /** 未处理告警总数 */
    @Select("SELECT COUNT(*) FROM mask_alert WHERE handled = 0")
    long countUnhandled();

    /** 未处理告警按等级计数（1 露鼻 / 2 未佩戴） */
    @Select("SELECT COUNT(*) FROM mask_alert WHERE handled = 0 AND mask_level = #{maskLevel}")
    long countUnhandledByLevel(@Param("maskLevel") int maskLevel);

    /** 处理告警：只能把未处理(0)改成已处理(1)，返回 0 说明已被处理过或不存在 */
    @Update("UPDATE mask_alert SET handled = 1, handle_time = NOW(), handle_note = #{note} "
            + "WHERE alert_id = #{alertId} AND handled = 0")
    int handle(@Param("alertId") long alertId, @Param("note") String note);
}