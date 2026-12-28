package com.sangtang.mask.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sangtang.mask.client.BoxClient;
import com.sangtang.mask.config.BoxProperties;
import com.sangtang.mask.entity.CaptureRecord;
import com.sangtang.mask.mapper.CaptureRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 抓拍同步服务：拉取 1037 → 解析 → 字段映射 → snap_id 去重入库（触发器自动生成 mask_check / mask_alert / stat_daily）。
 * 同时给 PushReceiverService 提供 774 data → CaptureRecord 的字段映射（toEntity）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CaptureSyncService {

    /** 盒子 trigger 时间格式 */
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    /** 1037 单页上限 50 */
    private static final int PAGE_SIZE = 50;

    private final BoxClient boxClient;
    private final BoxProperties props;
    private final CaptureRecordMapper recordMapper;
    private final ObjectMapper objectMapper;

    /**
     * 拉取并入库（按 start_no 翻页）。
     *
     * @param startTime 可空，yyyy-MM-dd HH:mm:ss（与 stopTime 成对）
     * @param stopTime  可空
     * @return 本次新增条数
     */
    @SuppressWarnings("unchecked")
    public int sync(String startTime, String stopTime) {
        int inserted = 0;
        for (int startNo = 1; ; startNo += PAGE_SIZE) {
            // 第 2 页起 start_no = 51、101 …；data 含 record / result_num / total_num
            Map<String, Object> data = boxClient.queryFaceCaptures(startNo, PAGE_SIZE, startTime, stopTime);
            if (data == null) {
                break;
            }
            List<Map<String, Object>> list = (List<Map<String, Object>>) data.getOrDefault("record", Collections.emptyList());
            if (list.isEmpty()) {
                break;
            }
            int pageInserted = 0;
            for (Map<String, Object> rec : list) {
                CaptureRecord e = toEntity(rec, "PULL");
                if (e.getSnapId() == null) {
                    continue;                               // 没有 snap_id 无法去重，跳过
                }
                pageInserted += recordMapper.insertIgnore(e); // 返回 1 才是新增
            }
            inserted += pageInserted;
            int total = toInt(data.get("total_num")) == null ? 0 : toInt(data.get("total_num"));
            // 终止条件：本页没有新增（全是老记录，说明已追平）或已到末页
            if (pageInserted == 0 || list.size() < PAGE_SIZE || startNo + PAGE_SIZE - 1 >= total) {
                break;
            }
        }
        log.info("盒子抓拍同步完成，本次新增 {} 条", inserted);
        return inserted;
    }

    /**
     * 盒子 1037 的 record / 774 的 data → capture_record 实体。
     * 字段来源：顶层公共字段 + face_attr（口罩/性别/年龄/帽型…）+ body_attr（帽型/上装颜色/…）。
     */
    @SuppressWarnings("unchecked")
    public CaptureRecord toEntity(Map<String, Object> rec, String source) {
        CaptureRecord e = new CaptureRecord();
        e.setChannelId(props.getChannelId());
        e.setChannel(toInt(rec.get("channel")));
        e.setCameraName((String) rec.get("camera_name"));
        e.setSnapId((String) rec.get("snap_id"));
        e.setSnapPath((String) rec.get("snap_path"));
        String trigger = (String) rec.get("trigger");
        e.setTriggerTime(trigger == null ? LocalDateTime.now() : LocalDateTime.parse(trigger, FMT));
        e.setSimilarity(toInt(rec.get("similarity")));
        e.setThreshold(toInt(rec.get("threshold")));
        e.setLibName((String) rec.get("lib_name"));
        e.setLibType(toInt(rec.get("lib_type")));
        e.setAliveType(toInt(rec.get("alive_type")));
        e.setObjLabel(toInt(rec.get("obj_label")));
        e.setSource(source);                              // PULL / PUSH

        // 人像识别字段（774 推送带；1037 没有则为 null）：告警类型、底库、人员档案、质量分等
        e.setAlarmType(toInt(rec.get("alarm_type")));
        e.setLibId(toInt(rec.get("lib_id")));
        e.setPersonName(emptyToNull((String) rec.get("person_name")));
        e.setPersonGender(rec.get("person_gender") == null ? null : String.valueOf(rec.get("person_gender")));
        e.setPersonAge(rec.get("person_age") == null ? null : String.valueOf(rec.get("person_age")));
        e.setPersonAddr(emptyToNull((String) rec.get("person_addr")));
        e.setPersonIdcard(emptyToNull((String) rec.get("person_idcard")));
        e.setQuality(toInt(rec.get("quality")));
        e.setRanking(toInt(rec.get("ranking")));
        e.setAppearCount(toInt(rec.get("appear_count")));
        e.setEventType(toInt(rec.get("event_type")));
        e.setImgId(emptyToNull((String) rec.get("img_id")));
        e.setImgPath(emptyToNull((String) rec.get("img_path")));

        // 人脸属性：口罩三态、性别、年龄、帽型、眼镜、表情
        Map<String, Object> fa = (Map<String, Object>) rec.get("face_attr");
        if (fa != null) {
            e.setRespirator((String) fa.get("st_respirator"));
            e.setRespiratorColor((String) fa.get("respirator_color"));
            e.setCapStyle((String) fa.get("cap_style"));
            e.setGenderCode((String) fa.get("gender_code"));
            e.setAgeGroup((String) fa.get("st_age"));
            e.setAgeValue(toDecimal(fa.get("st_age_value")));
            e.setGlassStyle((String) fa.get("glass_style"));
            e.setStExpression((String) fa.get("st_expression"));
        }
        // 人体属性：帽型（face 没有时兜底）、上装/下装颜色、鞋、帽色
        Map<String, Object> ba = (Map<String, Object>) rec.get("body_attr");
        if (ba != null) {
            if (e.getCapStyle() == null) {
                e.setCapStyle((String) ba.get("cap_style"));
            }
            e.setCapColor((String) ba.get("cap_color"));
            e.setCoatStyle((String) ba.get("coat_style"));
            e.setCoatColor((String) ba.get("coat_color"));
            e.setTrousersColor((String) ba.get("trousers_color"));
            e.setShoesStyle((String) ba.get("shoes_style"));
            if (e.getGenderCode() == null) {
                e.setGenderCode((String) ba.get("gender_code"));
            }
            if (e.getAgeGroup() == null) {
                e.setAgeGroup((String) ba.get("st_age"));
            }
        }
        // 774 未必带 obj_label：有 face_attr 记 1 人脸，否则有 body_attr 记 2 人体
        if (e.getObjLabel() == null) {
            e.setObjLabel(fa != null ? 1 : (ba != null ? 2 : null));
        }
        // 身份识别（仅人脸抓拍）：白名单命中 / 黑名单告警 / 陌生人
        if (e.getObjLabel() != null && e.getObjLabel() == 1) {
            e.setIdentityType(decideIdentity(e.getAlarmType(), e.getLibType(), e.getSimilarity(), e.getThreshold()));
        }
        // 原始报文整条存 raw_json，排查问题时对照文档用
        try {
            e.setRawJson(objectMapper.writeValueAsString(rec));
        } catch (JsonProcessingException ex) {
            e.setRawJson("{}");
        }
        return e;
    }

    /**
     * 身份判定（仅人脸抓拍）：
     * alarm_type=2/3 → 陌生人(0)；alarm_type=1 → lib_type=1 黑名单(2)，否则白名单命中(1)；
     * 没有 alarm_type（如 1037 拉取）时兜底用 similarity >= threshold 判白名单命中(1) / 陌生人(0)。
     */
    private Integer decideIdentity(Integer alarmType, Integer libType, Integer similarity, Integer threshold) {
        if (alarmType != null && (alarmType == 2 || alarmType == 3)) {
            return 0;
        }
        if (alarmType != null && alarmType == 1) {
            return (libType != null && libType == 1) ? 2 : 1;
        }
        if (similarity != null && threshold != null) {
            return similarity >= threshold ? 1 : 0;
        }
        return null;
    }

    /** 空串 / "null" 统一转 null */
    private String emptyToNull(String s) {
        return (s == null || s.isEmpty() || "null".equals(s)) ? null : s;
    }

    /** 稳健转 Integer：盒子部分字段可能是字符串/数字混合 */
    private Integer toInt(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Number) {
            return ((Number) v).intValue();
        }
        try {
            return Integer.valueOf(v.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 稳健转 BigDecimal（如 st_age_value = "37.000000"） */
    private BigDecimal toDecimal(Object v) {
        if (v == null) {
            return null;
        }
        try {
            return new BigDecimal(v.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}