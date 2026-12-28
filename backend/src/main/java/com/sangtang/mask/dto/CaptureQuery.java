package com.sangtang.mask.dto;

import lombok.Data;

/** 抓拍记录分页查询参数 */
@Data
public class CaptureQuery {

    private int pageNum = 1;
    private int pageSize = 10;
    /** 口罩等级：0合规 1露鼻 2未佩戴 */
    private Integer maskLevel;
    private Integer channel;
    /** 口罩原始枚举（st_respirator_full 等） */
    private String respirator;
    /** 时间范围 yyyy-MM-dd HH:mm:ss */
    private String startTime;
    private String endTime;
    /** 身份识别：0陌生人 1白名单命中 2黑名单告警 */
    private Integer identityType;
    /** 活体：1非活体 2活体 */
    private Integer aliveType;
    /** 告警类型：0无 1黑白名单 2/3陌生人库 */
    private Integer alarmType;
    /** 人员姓名模糊查询 */
    private String personName;
}