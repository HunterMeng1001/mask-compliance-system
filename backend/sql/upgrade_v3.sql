-- ============================================================
-- v3 人像识别功能升级脚本（一次性执行，重复执行 ALTER 会报 Duplicate column）
--   1) capture_record 增加人像比对/人员档案/活体/告警类型等列
--   2) 用 raw_json 回填老数据
--   3) 新增 person_alert 人像告警表 + 触发器（黑名单 / 陌生人库 / 非活体）
-- ============================================================

USE sensenebula;

-- 1. capture_record 增加人像识别相关列
ALTER TABLE capture_record
    ADD COLUMN alarm_type    TINYINT      NULL COMMENT '人脸告警类型 0无告警 1黑白名单告警 2陌生人库告警 3比中陌生人库告警' AFTER obj_label,
    ADD COLUMN lib_id        INT          NULL COMMENT '命中库ID' AFTER alarm_type,
    ADD COLUMN person_name   VARCHAR(64)  NULL COMMENT '命中人员姓名' AFTER lib_id,
    ADD COLUMN person_gender VARCHAR(16)  NULL COMMENT '人员档案性别' AFTER person_name,
    ADD COLUMN person_age    VARCHAR(16)  NULL COMMENT '人员档案年龄' AFTER person_gender,
    ADD COLUMN person_addr   VARCHAR(128) NULL COMMENT '人员档案地址' AFTER person_age,
    ADD COLUMN person_idcard VARCHAR(32)  NULL COMMENT '人员档案证件号' AFTER person_addr,
    ADD COLUMN quality       INT          NULL COMMENT '人脸质量分' AFTER person_idcard,
    ADD COLUMN ranking       INT          NULL COMMENT '比对排名' AFTER quality,
    ADD COLUMN appear_count  INT          NULL COMMENT '出现次数' AFTER ranking,
    ADD COLUMN event_type    TINYINT      NULL COMMENT '事件告警 0无 1徘徊 2逗留' AFTER appear_count,
    ADD COLUMN img_id        VARCHAR(64)  NULL COMMENT '命中底库图片ID' AFTER event_type,
    ADD COLUMN img_path      VARCHAR(255) NULL COMMENT '命中底库图片路径' AFTER img_id,
    ADD COLUMN identity_type TINYINT      NULL COMMENT '身份识别 0陌生人 1白名单命中 2黑名单告警' AFTER img_path;

-- 2. 从历史 raw_json 回填人像字段
UPDATE capture_record
SET alarm_type    = IF(JSON_TYPE(JSON_EXTRACT(raw_json, '$.alarm_type')) IS NOT NULL,
                       CAST(JSON_UNQUOTE(JSON_EXTRACT(raw_json, '$.alarm_type')) AS SIGNED), NULL),
    lib_id        = IF(JSON_TYPE(JSON_EXTRACT(raw_json, '$.lib_id')) IS NOT NULL,
                       CAST(JSON_UNQUOTE(JSON_EXTRACT(raw_json, '$.lib_id')) AS SIGNED), NULL),
    person_name   = NULLIF(JSON_UNQUOTE(JSON_EXTRACT(raw_json, '$.person_name')), 'null'),
    person_gender = NULLIF(JSON_UNQUOTE(JSON_EXTRACT(raw_json, '$.person_gender')), 'null'),
    person_age    = NULLIF(JSON_UNQUOTE(JSON_EXTRACT(raw_json, '$.person_age')), 'null'),
    person_addr   = NULLIF(JSON_UNQUOTE(JSON_EXTRACT(raw_json, '$.person_addr')), 'null'),
    person_idcard = NULLIF(JSON_UNQUOTE(JSON_EXTRACT(raw_json, '$.person_idcard')), 'null'),
    quality       = IF(JSON_TYPE(JSON_EXTRACT(raw_json, '$.quality')) IS NOT NULL,
                       CAST(JSON_UNQUOTE(JSON_EXTRACT(raw_json, '$.quality')) AS SIGNED), NULL),
    ranking       = IF(JSON_TYPE(JSON_EXTRACT(raw_json, '$.ranking')) IS NOT NULL,
                       CAST(JSON_UNQUOTE(JSON_EXTRACT(raw_json, '$.ranking')) AS SIGNED), NULL),
    appear_count  = IF(JSON_TYPE(JSON_EXTRACT(raw_json, '$.appear_count')) IS NOT NULL,
                       CAST(JSON_UNQUOTE(JSON_EXTRACT(raw_json, '$.appear_count')) AS SIGNED), NULL),
    event_type    = IF(JSON_TYPE(JSON_EXTRACT(raw_json, '$.event_type')) IS NOT NULL,
                       CAST(JSON_UNQUOTE(JSON_EXTRACT(raw_json, '$.event_type')) AS SIGNED), NULL),
    img_id        = NULLIF(JSON_UNQUOTE(JSON_EXTRACT(raw_json, '$.img_id')), 'null'),
    img_path      = NULLIF(JSON_UNQUOTE(JSON_EXTRACT(raw_json, '$.img_path')), 'null');

-- 3. 回填身份识别：陌生人=0 / 白名单命中=1 / 黑名单告警=2
UPDATE capture_record
SET identity_type = CASE
        WHEN alarm_type IN (2, 3) THEN 0
        WHEN alarm_type = 1 THEN IF(lib_type = 1, 2, 1)
        WHEN similarity IS NOT NULL AND threshold IS NOT NULL AND similarity >= threshold THEN 1
        WHEN similarity IS NOT NULL AND threshold IS NOT NULL THEN 0
        ELSE NULL
    END
WHERE obj_label = 1;

-- 4. 人像告警表 + 触发器
CREATE TABLE IF NOT EXISTS person_alert (
    alert_id    BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '告警主键',
    record_id   BIGINT       NOT NULL COMMENT '对应抓拍记录',
    alert_type  TINYINT      NOT NULL COMMENT '1黑名单告警 2陌生人库告警 3非活体告警',
    alert_time  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '告警时间',
    handled     TINYINT      DEFAULT 0 COMMENT '0未处理 1已处理',
    handle_time DATETIME     NULL COMMENT '处理时间',
    handle_note VARCHAR(255) NULL COMMENT '处理备注',
    UNIQUE KEY uk_person_alert (record_id, alert_type),
    KEY idx_person_alert_handled (handled, alert_time),
    CONSTRAINT fk_person_alert_record FOREIGN KEY (record_id) REFERENCES capture_record (record_id) ON DELETE CASCADE
) COMMENT '人像告警表（黑名单/陌生人库/非活体）';

DROP TRIGGER IF EXISTS trg_record_person_alert;
DELIMITER $$
CREATE TRIGGER trg_record_person_alert
AFTER INSERT ON capture_record
FOR EACH ROW
BEGIN
    IF NEW.obj_label = 1 THEN
        IF NEW.identity_type = 2 OR (NEW.alarm_type = 1 AND NEW.lib_type = 1) THEN
            INSERT IGNORE INTO person_alert (record_id, alert_type, alert_time) VALUES (NEW.record_id, 1, NOW());
        END IF;
        IF NEW.alarm_type IN (2, 3) THEN
            INSERT IGNORE INTO person_alert (record_id, alert_type, alert_time) VALUES (NEW.record_id, 2, NOW());
        END IF;
        IF NEW.alive_type = 1 THEN
            INSERT IGNORE INTO person_alert (record_id, alert_type, alert_time) VALUES (NEW.record_id, 3, NOW());
        END IF;
    END IF;
END$$
DELIMITER ;

-- 5. 历史数据回填人像告警（当前库里黑名单/陌生人库/非活体均 0 条，可重复执行）
INSERT IGNORE INTO person_alert (record_id, alert_type, alert_time)
SELECT record_id, 1, NOW() FROM capture_record WHERE obj_label = 1 AND identity_type = 2;
INSERT IGNORE INTO person_alert (record_id, alert_type, alert_time)
SELECT record_id, 2, NOW() FROM capture_record WHERE obj_label = 1 AND alarm_type IN (2, 3);
INSERT IGNORE INTO person_alert (record_id, alert_type, alert_time)
SELECT record_id, 3, NOW() FROM capture_record WHERE obj_label = 1 AND alive_type = 1;