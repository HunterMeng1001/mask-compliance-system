-- ============================================================
-- v2 功能扩展升级脚本（可重复执行）
--   1) mask_alert 口罩违规告警表 + 触发器 + 历史数据回填
--   2) advice_rule 补充「帽型 × 上装颜色」穿搭规则
-- ============================================================

USE sensenebula;

-- 1. 口罩违规告警表
CREATE TABLE IF NOT EXISTS mask_alert (
    alert_id    BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '告警主键',
    record_id   BIGINT       NOT NULL COMMENT '对应抓拍记录',
    mask_level  TINYINT      NOT NULL COMMENT '1露鼻 2未佩戴',
    alert_time  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '告警时间',
    handled     TINYINT      DEFAULT 0 COMMENT '0未处理 1已处理',
    handle_time DATETIME     NULL COMMENT '处理时间',
    handle_note VARCHAR(255) NULL COMMENT '处理备注',
    UNIQUE KEY uk_alert_record (record_id),
    KEY idx_alert_handled (handled, alert_time),
    CONSTRAINT fk_alert_record FOREIGN KEY (record_id) REFERENCES capture_record (record_id) ON DELETE CASCADE
) COMMENT '口罩违规告警表';

-- 2. 穿搭规则（OutfitService 的规则编码）
INSERT INTO advice_rule (rule_code, rule_type, condition_expr, advice_text, priority) VALUES
('CAP_SAFETY', 'cap', 'cap_style=st_hard_hat', '安全帽：工装/安全场景，建议搭配反光衣并规范佩戴', 20),
('CAP_UNKNOWN', 'cap', 'cap_style IS NULL OR LIKE %agnostic%', '未能识别帽饰，建议正对镜头重拍以获取穿搭建议', 1),
('CAP_NONE_NEUTRAL', 'cap', 'cap_style=none AND coat_color IN (black,white,gray)', '未佩戴帽饰；上装为黑白灰中性色，可搭配棒球帽或渔夫帽增加层次，黑白灰帽款最百搭', 15),
('CAP_NONE_COLOR', 'cap', 'cap_style=none AND coat_color 彩色', '未佩戴帽饰；上装颜色较亮，建议搭配黑/白/灰帽款平衡色彩', 12),
('CAP_NONE_UNKNOWN', 'cap', 'cap_style=none AND coat_color IS NULL', '未佩戴帽饰；未能识别上装颜色，建议选择黑白灰百搭帽款', 10),
('CAP_BASEBALL_NEUTRAL', 'cap', 'cap_style=cap AND coat_color IN (black,white,gray)', '棒球帽 + 黑白灰上装：运动休闲风，协调度高', 18),
('CAP_BASEBALL_COLOR', 'cap', 'cap_style=cap AND coat_color 彩色', '棒球帽 + 彩色上装：撞色较有个性，下装建议黑白灰呼应', 14),
('CAP_BASEBALL_UNKNOWN', 'cap', 'cap_style=cap AND coat_color IS NULL', '棒球帽；未能识别上装颜色，建议搭配黑白灰上装更协调', 11),
('CAP_HAT_NEUTRAL', 'cap', 'cap_style IN (bonnet,bucket_hat) AND coat_color IN (black,white,gray)', '渔夫帽/礼帽 + 黑白灰上装：风格统一，搭配协调', 16),
('CAP_HAT_COLOR', 'cap', 'cap_style IN (bonnet,bucket_hat) AND coat_color 彩色', '渔夫帽/礼帽 + 彩色上装：注意上下装色彩呼应', 13),
('CAP_HAT_UNKNOWN', 'cap', 'cap_style IN (bonnet,bucket_hat) AND coat_color IS NULL', '渔夫帽/礼帽；未能识别上装颜色，建议搭配素色上装', 9)
ON DUPLICATE KEY UPDATE advice_text = VALUES(advice_text);

-- 3. mask_check 新增判定时自动生成告警（露鼻=1 / 未佩戴=2）
DROP TRIGGER IF EXISTS trg_mask_check_alert;
DELIMITER $$
CREATE TRIGGER trg_mask_check_alert
AFTER INSERT ON mask_check
FOR EACH ROW
BEGIN
    IF NEW.mask_level IN (1, 2) THEN
        INSERT IGNORE INTO mask_alert (record_id, mask_level, alert_time)
        VALUES (NEW.record_id, NEW.mask_level, NOW());
    END IF;
END$$
DELIMITER ;

-- 4. 历史数据回填告警
INSERT IGNORE INTO mask_alert (record_id, mask_level, alert_time)
SELECT record_id, mask_level, COALESCE(check_time, NOW())
FROM mask_check
WHERE mask_level IN (1, 2);

-- 5. 调整 trg_record_after_insert：无口罩字段的抓拍（如人体抓拍）也累加 stat_daily.total
DROP TRIGGER IF EXISTS trg_record_after_insert;
DELIMITER $$
CREATE TRIGGER trg_record_after_insert
AFTER INSERT ON capture_record
FOR EACH ROW
BEGIN
    IF NEW.respirator IS NOT NULL THEN
        INSERT INTO mask_check
            (record_id, respirator_code, mask_level, suggestion, check_time)
        VALUES (
            NEW.record_id,
            NEW.respirator,
            fn_mask_level(NEW.respirator),
            CASE fn_mask_level(NEW.respirator)
                WHEN 0 THEN '口罩佩戴规范'
                WHEN 1 THEN '口罩未遮住鼻部，请规范佩戴'
                WHEN 2 THEN '未佩戴口罩，请及时佩戴'
                ELSE '口罩状态未知'
            END,
            NOW()
        );
    ELSE
        INSERT INTO stat_daily (stat_date, channel_id, total, mask_ok, mask_bad, mask_none)
        VALUES (DATE(NEW.trigger_time), NEW.channel_id, 1, 0, 0, 0)
        ON DUPLICATE KEY UPDATE total = total + 1;
    END IF;
END$$
DELIMITER ;