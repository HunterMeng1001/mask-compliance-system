package com.sangtang.mask.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 抓拍记录实体，对应表 capture_record。
 * 1037 人脸抓拍 / 774 推送的字段都落到这张表；写入后由触发器自动生成 mask_check / mask_alert / stat_daily。
 */
@Data
@TableName("capture_record")
public class CaptureRecord {

    @TableId(type = IdType.AUTO)
    private Long recordId;

    /** 所属通道 FK -> camera.channel_id */
    private Long channelId;
    /** 盒子返回的通道号（2） */
    private Integer channel;
    /** 相机名称（channel） */
    private String cameraName;
    /** 盒子抓拍 ID，唯一索引，入库去重键 */
    private String snapId;
    /** 抓拍图片相对路径（拼 http://ip:port/ws/ 可访问） */
    private String snapPath;

    /** 抓拍时间（盒子 trigger 字段，yyyy-MM-dd HH:mm:ss） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime triggerTime;

    /** 性别 female/male */
    private String genderCode;
    /** 年龄分组 st_old/st_adult/st_child */
    private String ageGroup;
    /** 年龄数值 */
    private BigDecimal ageValue;
    /** 口罩状态原始枚举：st_respirator_full/nose/mouth（人脸抓拍才有） */
    private String respirator;
    /** 口罩颜色 */
    private String respiratorColor;
    /** 帽型：hat_style_type_none/cap/cap_style_agnostic/st_hard_hat 等 */
    private String capStyle;
    /** 帽子颜色（盒子上未返回） */
    private String capColor;
    /** 眼镜 */
    private String glassStyle;
    /** 表情 */
    private String stExpression;
    /** 上衣款式 */
    private String coatStyle;
    /** 上衣颜色（人体抓拍实测有 black/white 等） */
    private String coatColor;
    /** 下衣颜色 */
    private String trousersColor;
    /** 鞋类型 */
    private String shoesStyle;
    /** 与底库比对相似度 */
    private Integer similarity;
    /** 比对阈值 */
    private Integer threshold;
    /** 命中库名称 */
    private String libName;
    /** 库类型 1黑名单 2白名单 */
    private Integer libType;
    /** 活体类型 1非活体 2活体 */
    private Integer aliveType;
    /** 标识 1人脸 2人体（774 推送带） */
    private Integer objLabel;
    /** 人脸告警类型：0无告警 1黑白名单告警 2陌生人库告警 3比中陌生人库告警 */
    private Integer alarmType;
    /** 命中库 ID */
    private Integer libId;
    /** 命中人员姓名（未命中时盒子也会填最近的人名，不能当命中依据） */
    private String personName;
    /** 人员档案性别（1男 0女，盒子原值） */
    private String personGender;
    /** 人员档案年龄（盒子原值） */
    private String personAge;
    /** 人员档案地址 */
    private String personAddr;
    /** 人员档案证件号 */
    private String personIdcard;
    /** 人脸质量分 */
    private Integer quality;
    /** 比对排名 */
    private Integer ranking;
    /** 出现次数 */
    private Integer appearCount;
    /** 事件告警：0无 1徘徊 2逗留 */
    private Integer eventType;
    /** 命中底库图片 ID */
    private String imgId;
    /** 命中底库图片路径 */
    private String imgPath;
    /** 身份识别：0陌生人（未命中） 1白名单命中 2黑名单告警 */
    private Integer identityType;
    /** 数据来源 PULL=1037 拉取 / PUSH=774 推送 */
    private String source;
    /** 盒子原始报文 JSON，便于追溯 */
    private String rawJson;

    /** 入库时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}