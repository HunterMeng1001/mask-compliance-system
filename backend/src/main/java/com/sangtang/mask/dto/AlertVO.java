package com.sangtang.mask.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/** 口罩违规告警展示对象 */
@Data
public class AlertVO {

    private Long alertId;
    private Long recordId;
    private Integer channel;
    private String cameraName;
    private String snapPath;
    private String snapUrl;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime triggerTime;

    private String respirator;
    private Integer maskLevel;
    private String suggestion;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime alertTime;

    /** 0未处理 1已处理 */
    private Integer handled;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime handleTime;

    private String handleNote;
}