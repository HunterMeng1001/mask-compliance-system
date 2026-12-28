package com.sangtang.mask.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/** 人像告警展示对象（黑名单 / 陌生人库 / 非活体） */
@Data
public class PersonAlertVO {

    private Long alertId;
    private Long recordId;
    /** 1黑名单告警 2陌生人库告警 3非活体告警 */
    private Integer alertType;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime alertTime;

    /** 0未处理 1已处理 */
    private Integer handled;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime handleTime;

    private String handleNote;

    private String snapPath;
    private String snapUrl;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime triggerTime;

    private String personName;
    private String personGender;
    private String personAge;
    private Integer aliveType;
    private Integer identityType;
    private Integer alarmType;
    private String libName;
    private Integer libType;
    private Integer similarity;
    private Integer threshold;
}