package com.sangtang.mask.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 抓拍记录 + 口罩判定 + 人像识别 的列表展示对象 */
@Data
public class CaptureVO {

    private Long recordId;
    private Integer channel;
    private String cameraName;
    private String snapId;
    private String snapPath;
    /** 盒子图片访问地址 */
    private String snapUrl;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime triggerTime;

    private String genderCode;
    private String ageGroup;
    private BigDecimal ageValue;
    /** 口罩原始枚举 */
    private String respirator;
    private String respiratorColor;
    private String capStyle;
    private String glassStyle;
    private String coatStyle;
    private String coatColor;
    /** 底库比对相似度 / 阈值 / 库名 / 库类型（1黑名单 2白名单） */
    private Integer similarity;
    private Integer threshold;
    private String libName;
    private Integer libType;
    /** 活体类型 1非活体 2活体 */
    private Integer aliveType;
    /** 告警类型 0无 1黑白名单 2/3陌生人库 */
    private Integer alarmType;
    /** 身份识别 0陌生人 1白名单命中 2黑名单告警 */
    private Integer identityType;
    /** 命中人员档案（未命中时 personName 为最相似人名，仅供参考） */
    private String personName;
    private String personGender;
    private String personAge;
    private Integer quality;
    /** 数据来源 PULL / PUSH */
    private String source;
    /** 口罩等级 0合规 1露鼻 2未佩戴 -1未知 */
    private Integer maskLevel;
    private String suggestion;
}