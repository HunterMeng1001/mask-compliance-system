package com.sangtang.mask.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sangtang.mask.dto.CaptureQuery;
import com.sangtang.mask.dto.CaptureVO;
import com.sangtang.mask.entity.CaptureRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * 抓拍记录 Mapper：去重入库 + 联表分页查询（口罩判定 + 人像识别字段）。
 */
@Mapper
public interface CaptureRecordMapper extends BaseMapper<CaptureRecord> {

    /**
     * 依赖 snap_id 唯一索引实现去重：重复记录直接被忽略（返回 0，不触发任何触发器）。
     * 返回 1 表示本次真正新增，会触发 trg_record_after_insert / trg_record_person_alert。
     */
    @Insert("INSERT IGNORE INTO capture_record(channel_id, channel, camera_name, snap_id, snap_path, trigger_time, "
            + "gender_code, age_group, age_value, respirator, respirator_color, cap_style, cap_color, glass_style, st_expression, "
            + "coat_style, coat_color, trousers_color, shoes_style, similarity, threshold, lib_name, lib_type, "
            + "alive_type, obj_label, alarm_type, lib_id, person_name, person_gender, person_age, person_addr, person_idcard, "
            + "quality, ranking, appear_count, event_type, img_id, img_path, identity_type, source, raw_json) VALUES ("
            + "#{channelId}, #{channel}, #{cameraName}, #{snapId}, #{snapPath}, #{triggerTime}, "
            + "#{genderCode}, #{ageGroup}, #{ageValue}, #{respirator}, #{respiratorColor}, #{capStyle}, #{capColor}, #{glassStyle}, #{stExpression}, "
            + "#{coatStyle}, #{coatColor}, #{trousersColor}, #{shoesStyle}, #{similarity}, #{threshold}, #{libName}, #{libType}, "
            + "#{aliveType}, #{objLabel}, #{alarmType}, #{libId}, #{personName}, #{personGender}, #{personAge}, #{personAddr}, #{personIdcard}, "
            + "#{quality}, #{ranking}, #{appearCount}, #{eventType}, #{imgId}, #{imgPath}, #{identityType}, #{source}, #{rawJson})")
    int insertIgnore(CaptureRecord record);

    /**
     * 抓拍记录分页（联表 mask_check 带口罩等级 mask_level / 提示 suggestion）。
     * 支持按 maskLevel、channel、respirator、identityType、aliveType、alarmType、personName、时间范围过滤；
     * 按抓拍时间倒序。
     */
    @Select("<script>"
            + "SELECT r.record_id, r.channel, r.camera_name, r.snap_id, r.snap_path, r.trigger_time, "
            + "r.gender_code, r.age_group, r.age_value, r.respirator, r.respirator_color, r.cap_style, r.glass_style, "
            + "r.coat_style, r.coat_color, r.similarity, r.threshold, r.lib_name, r.lib_type, r.alive_type, "
            + "r.alarm_type, r.identity_type, r.person_name, r.person_gender, r.person_age, r.quality, "
            + "r.source, m.mask_level, m.suggestion "
            + "FROM capture_record r LEFT JOIN mask_check m ON m.record_id = r.record_id "
            + "<where>"
            + "<if test='q.maskLevel != null'> AND m.mask_level = #{q.maskLevel} </if>"
            + "<if test='q.channel != null'> AND r.channel = #{q.channel} </if>"
            + "<if test='q.respirator != null and q.respirator != \"\"'> AND r.respirator = #{q.respirator} </if>"
            + "<if test='q.identityType != null'> AND r.identity_type = #{q.identityType} </if>"
            + "<if test='q.aliveType != null'> AND r.alive_type = #{q.aliveType} </if>"
            + "<if test='q.alarmType != null'> AND r.alarm_type = #{q.alarmType} </if>"
            + "<if test='q.personName != null and q.personName != \"\"'> AND r.person_name LIKE CONCAT('%', #{q.personName}, '%') </if>"
            + "<if test='q.startTime != null and q.startTime != \"\"'> AND r.trigger_time &gt;= #{q.startTime} </if>"
            + "<if test='q.endTime != null and q.endTime != \"\"'> AND r.trigger_time &lt;= #{q.endTime} </if>"
            + "</where> ORDER BY r.trigger_time DESC"
            + "</script>")
    IPage<CaptureVO> selectCapturePage(Page<CaptureVO> page, @Param("q") CaptureQuery q);
}