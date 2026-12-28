-- ============================================================
-- 商汤 SenseNebula-AIE 边缘节点 口罩合规检测 数据库脚本
-- 库名：sensenebula   编码：utf8mb4
-- 与《3-数据库设计报告》一致，另为对接盒子补充了少量列
-- ============================================================

DROP DATABASE IF EXISTS sensenebula;
CREATE DATABASE sensenebula DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE sensenebula;

-- 表1 边缘设备表
CREATE TABLE edge_device (
    device_id      BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '设备主键',
    device_name    VARCHAR(64)  NOT NULL COMMENT '设备名称',
    ip             VARCHAR(32)  NOT NULL COMMENT '设备 IP',
    port           INT          DEFAULT 80 COMMENT 'HTTP 端口',
    sessionid      VARCHAR(128) NULL COMMENT '登录会话标识',
    session_expire DATETIME     NULL COMMENT '会话过期时间',
    status         TINYINT      DEFAULT 0 COMMENT '0离线 1在线',
    create_time    DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) COMMENT '边缘设备表';

-- 表2 相机通道表
CREATE TABLE camera (
    channel_id  BIGINT      PRIMARY KEY AUTO_INCREMENT COMMENT '通道主键',
    device_id   BIGINT      NOT NULL COMMENT '所属设备',
    channel_no  INT         NOT NULL COMMENT '盒子通道号（实测 2）',
    camera_name VARCHAR(64) NULL COMMENT '相机名称',
    position    VARCHAR(128) NULL COMMENT '安装位置',
    task_type   VARCHAR(32) NULL COMMENT '任务类型（face/body）',
    status      TINYINT     DEFAULT 0 COMMENT '通道状态 1在线',
    UNIQUE KEY uk_device_channel (device_id, channel_no),
    CONSTRAINT fk_camera_device FOREIGN KEY (device_id) REFERENCES edge_device (device_id)
) COMMENT '相机通道表';

-- 表3 抓拍记录表
CREATE TABLE capture_record (
    record_id        BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '记录主键',
    channel_id       BIGINT       NULL COMMENT '所属通道 FK->camera',
    channel          INT          NULL COMMENT '盒子返回的通道号',
    camera_name      VARCHAR(64)  NULL COMMENT '相机名称',
    snap_id          VARCHAR(64)  NULL COMMENT '盒子抓拍 ID（去重键）',
    snap_path        VARCHAR(255) NULL COMMENT '抓拍图片路径',
    trigger_time     DATETIME     NULL COMMENT '抓拍时间',
    gender_code      VARCHAR(16)  NULL COMMENT '性别 female/male',
    age_group        VARCHAR(16)  NULL COMMENT '年龄分组 st_old/st_adult/st_child',
    age_value        DECIMAL(6,2) NULL COMMENT '年龄数值',
    respirator       VARCHAR(32)  NULL COMMENT '口罩状态 st_respirator 原始枚举',
    respirator_color VARCHAR(32)  NULL COMMENT '口罩颜色',
    cap_style        VARCHAR(48)  NULL COMMENT '帽型（附录B/C）',
    cap_color        VARCHAR(16)  NULL COMMENT '帽子颜色',
    glass_style      VARCHAR(48)  NULL COMMENT '眼镜',
    st_expression    VARCHAR(32)  NULL COMMENT '表情',
    coat_style       VARCHAR(32)  NULL COMMENT '上衣款式',
    coat_color       VARCHAR(16)  NULL COMMENT '上衣颜色',
    trousers_color   VARCHAR(16)  NULL COMMENT '下衣颜色',
    shoes_style      VARCHAR(32)  NULL COMMENT '鞋类型',
    similarity       INT          NULL COMMENT '比对相似度',
    threshold        INT          NULL COMMENT '比对阈值',
    lib_name         VARCHAR(64)  NULL COMMENT '库名称',
    lib_type         TINYINT      NULL COMMENT '库类型 1黑名单 2白名单',
    alive_type       TINYINT      NULL COMMENT '活体类型 1非活体 2活体',
    obj_label        TINYINT      NULL COMMENT '标识 1人脸 2人体',
    alarm_type       TINYINT      NULL COMMENT '人脸告警类型 0无告警 1黑白名单告警 2陌生人库告警 3比中陌生人库告警',
    lib_id           INT          NULL COMMENT '命中库ID',
    person_name      VARCHAR(64)  NULL COMMENT '命中人员姓名',
    person_gender    VARCHAR(16)  NULL COMMENT '人员档案性别',
    person_age       VARCHAR(16)  NULL COMMENT '人员档案年龄',
    person_addr      VARCHAR(128) NULL COMMENT '人员档案地址',
    person_idcard    VARCHAR(32)  NULL COMMENT '人员档案证件号',
    quality          INT          NULL COMMENT '人脸质量分',
    ranking          INT          NULL COMMENT '比对排名',
    appear_count     INT          NULL COMMENT '出现次数',
    event_type       TINYINT      NULL COMMENT '事件告警 0无 1徘徊 2逗留',
    img_id           VARCHAR(64)  NULL COMMENT '命中底库图片ID',
    img_path         VARCHAR(255) NULL COMMENT '命中底库图片路径',
    identity_type    TINYINT      NULL COMMENT '身份识别 0陌生人 1白名单命中 2黑名单告警',
    source           VARCHAR(16)  DEFAULT 'PULL' COMMENT '数据来源 PULL拉取 PUSH推送',
    raw_json         JSON         NULL COMMENT '盒子原始报文',
    create_time      DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '入库时间',
    UNIQUE KEY uk_snap_id (snap_id),
    KEY idx_channel_time (channel_id, trigger_time),
    KEY idx_trigger_time (trigger_time),
    KEY idx_respirator (respirator),
    KEY idx_cap_style (cap_style),
    CONSTRAINT fk_record_camera FOREIGN KEY (channel_id) REFERENCES camera (channel_id)
) COMMENT '抓拍记录表';

-- 表4 口罩判定表
CREATE TABLE mask_check (
    check_id        BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '判定主键',
    record_id       BIGINT       NOT NULL COMMENT '对应抓拍记录',
    respirator_code VARCHAR(32)  NULL COMMENT '口罩原始枚举',
    mask_level      TINYINT      NULL COMMENT '0合规 1露鼻 2未戴 -1未知',
    suggestion      VARCHAR(255) NULL COMMENT '提示文案',
    check_time      DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '判定时间',
    UNIQUE KEY uk_mask_record (record_id),
    CONSTRAINT fk_check_record FOREIGN KEY (record_id) REFERENCES capture_record (record_id) ON DELETE CASCADE
) COMMENT '口罩判定表';

-- 表4-1 口罩违规告警表（mask_level=1 露鼻 / 2 未佩戴 时由触发器写入）
CREATE TABLE mask_alert (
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

-- 表4-2 人像告警表（黑名单 / 陌生人库 / 非活体，由触发器 trg_record_person_alert 写入）
CREATE TABLE person_alert (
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

-- 表5 穿搭规则表
CREATE TABLE advice_rule (
    rule_id        BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '规则主键',
    rule_code      VARCHAR(32)  UNIQUE COMMENT '规则编码',
    rule_type      VARCHAR(16)  NULL COMMENT 'color/cap/occasion',
    condition_expr VARCHAR(255) NULL COMMENT '匹配条件表达式',
    advice_text    VARCHAR(500) NULL COMMENT '建议文案',
    priority       INT          DEFAULT 0 COMMENT '优先级',
    enabled        TINYINT      DEFAULT 1 COMMENT '是否启用'
) COMMENT '穿搭规则表';

-- 表6 穿搭建议表
CREATE TABLE outfit_advice (
    advice_id   BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '建议主键',
    record_id   BIGINT       NOT NULL COMMENT '对应抓拍记录',
    rule_id     BIGINT       NULL COMMENT '命中规则',
    score       INT          NULL COMMENT '协调度评分 0-100',
    advice_text VARCHAR(500) NULL COMMENT '建议内容',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '生成时间',
    CONSTRAINT fk_advice_record FOREIGN KEY (record_id) REFERENCES capture_record (record_id),
    CONSTRAINT fk_advice_rule FOREIGN KEY (rule_id) REFERENCES advice_rule (rule_id)
) COMMENT '穿搭建议表';

-- 表7 每日统计表
CREATE TABLE stat_daily (
    stat_id    BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '统计主键',
    stat_date  DATE   NOT NULL COMMENT '统计日期',
    channel_id BIGINT NOT NULL COMMENT '通道',
    total      INT    DEFAULT 0 COMMENT '抓拍总数',
    mask_ok    INT    DEFAULT 0 COMMENT '规范佩戴数',
    mask_bad   INT    DEFAULT 0 COMMENT '露鼻不规范数',
    mask_none  INT    DEFAULT 0 COMMENT '未佩戴数',
    UNIQUE KEY uk_date_channel (stat_date, channel_id),
    CONSTRAINT fk_stat_camera FOREIGN KEY (channel_id) REFERENCES camera (channel_id)
) COMMENT '每日统计表';

-- 表8 系统用户表
CREATE TABLE sys_user (
    user_id     BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '用户主键',
    username    VARCHAR(64)  UNIQUE COMMENT '用户名',
    password    VARCHAR(128) NOT NULL COMMENT '加密密码',
    role        VARCHAR(32)  DEFAULT 'user' COMMENT '角色',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) COMMENT '系统用户表';

-- ===================== 视图 =====================

CREATE OR REPLACE VIEW v_mask_detail AS
SELECT r.record_id,
       d.device_name,
       c.camera_name,
       r.channel_id,
       r.trigger_time,
       r.snap_path,
       r.respirator,
       m.mask_level,
       m.suggestion
FROM capture_record r
JOIN camera c      ON r.channel_id = c.channel_id
JOIN edge_device d ON c.device_id = d.device_id
LEFT JOIN mask_check m ON m.record_id = r.record_id;

CREATE OR REPLACE VIEW v_daily_mask_stat AS
SELECT DATE(r.trigger_time) AS stat_date,
       r.channel_id,
       COUNT(*) AS total,
       SUM(m.mask_level = 0) AS mask_ok,
       SUM(m.mask_level = 1) AS mask_bad,
       SUM(m.mask_level = 2) AS mask_none,
       ROUND(100 * SUM(m.mask_level = 0) / COUNT(*), 2) AS compliance_rate
FROM capture_record r
LEFT JOIN mask_check m ON m.record_id = r.record_id
GROUP BY DATE(r.trigger_time), r.channel_id;

CREATE OR REPLACE VIEW v_cap_distribution AS
SELECT cap_style, cap_color, COUNT(*) AS cnt
FROM capture_record
WHERE cap_style IS NOT NULL
GROUP BY cap_style, cap_color;

-- ===================== 函数 =====================

DELIMITER $$
CREATE FUNCTION fn_mask_level(p_respirator VARCHAR(32))
RETURNS TINYINT
DETERMINISTIC
BEGIN
    CASE p_respirator
        WHEN 'st_respirator_full'  THEN RETURN 0;   -- 正常佩戴
        WHEN 'st_respirator_nose'  THEN RETURN 1;   -- 露鼻，未规范
        WHEN 'st_respirator_mouth' THEN RETURN 2;   -- 未佩戴
        ELSE RETURN -1;                             -- 未知/无该字段
    END CASE;
END$$

CREATE FUNCTION fn_color_harmony(p_cap VARCHAR(16), p_coat VARCHAR(16))
RETURNS VARCHAR(32)
DETERMINISTIC
BEGIN
    IF p_cap IS NULL OR p_coat IS NULL THEN
        RETURN '信息不足';
    ELSEIF p_cap IN ('black','white','gray') THEN
        RETURN '百搭协调';
    ELSEIF p_cap = p_coat THEN
        RETURN '同色协调';
    ELSEIF (p_cap='blue'   AND p_coat='green')
        OR (p_cap='red'    AND p_coat='purple')
        OR (p_cap='yellow' AND p_coat='green') THEN
        RETURN '邻近色协调';
    ELSE
        RETURN '对比撞色，建议用黑白灰下装呼应';
    END IF;
END$$

-- ===================== 触发器 =====================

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
        -- 无口罩字段（如人体抓拍）：只累加抓拍总数
        INSERT INTO stat_daily (stat_date, channel_id, total, mask_ok, mask_bad, mask_none)
        VALUES (DATE(NEW.trigger_time), NEW.channel_id, 1, 0, 0, 0)
        ON DUPLICATE KEY UPDATE total = total + 1;
    END IF;
END$$

CREATE TRIGGER trg_mask_after_insert
AFTER INSERT ON mask_check
FOR EACH ROW
BEGIN
    DECLARE v_date DATE;
    DECLARE v_channel BIGINT;

    SELECT DATE(trigger_time), channel_id
      INTO v_date, v_channel
    FROM capture_record
    WHERE record_id = NEW.record_id;

    INSERT INTO stat_daily
        (stat_date, channel_id, total, mask_ok, mask_bad, mask_none)
    VALUES
        (v_date, v_channel, 1,
         IF(NEW.mask_level = 0, 1, 0),
         IF(NEW.mask_level = 1, 1, 0),
         IF(NEW.mask_level = 2, 1, 0))
    ON DUPLICATE KEY UPDATE
        total     = total + 1,
        mask_ok   = mask_ok   + VALUES(mask_ok),
        mask_bad  = mask_bad  + VALUES(mask_bad),
        mask_none = mask_none + VALUES(mask_none);
END$$

-- 判定为违规时自动生成未处理告警
CREATE TRIGGER trg_mask_check_alert
AFTER INSERT ON mask_check
FOR EACH ROW
BEGIN
    IF NEW.mask_level IN (1, 2) THEN
        INSERT IGNORE INTO mask_alert (record_id, mask_level, alert_time)
        VALUES (NEW.record_id, NEW.mask_level, NOW());
    END IF;
END$$

-- 人脸抓拍入库后自动生成人像告警：黑名单 / 陌生人库 / 非活体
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

-- ===================== 初始化数据 =====================
INSERT INTO edge_device (device_id, device_name, ip, port, status)
VALUES (1, 'SenseNebula-AIE 边缘节点', '192.168.1.101', 80, 1);

-- 实测盒子人脸抓拍通道号是 2
INSERT INTO camera (channel_id, device_id, channel_no, camera_name, task_type, status)
VALUES (1, 1, 2, 'channel', 'face', 1);

-- 常用穿搭规则示例（CAP_NEUTRAL/SAME/CONTRAST 对应 fn_color_harmony；其余对应 OutfitService 的帽型 × 上装颜色规则）
INSERT INTO advice_rule (rule_code, rule_type, condition_expr, advice_text, priority) VALUES
('CAP_NEUTRAL', 'color', 'cap IN (black,white,gray)', '黑白灰帽型百搭，可搭配任意颜色上装', 10),
('CAP_SAME',    'color', 'cap = coat',               '帽色与上装同色，整体协调统一', 8),
('CAP_CONTRAST','color', '其他撞色',                 '帽色与上装撞色，建议用黑白灰下装呼应', 5),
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
('CAP_HAT_UNKNOWN', 'cap', 'cap_style IN (bonnet,bucket_hat) AND coat_color IS NULL', '渔夫帽/礼帽；未能识别上装颜色，建议搭配素色上装', 9);