package com.sangtang.mask.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/** 穿搭建议展示对象（outfit_advice 联 capture_record / advice_rule） */
@Data
public class OutfitVO {

    private Long adviceId;
    private Long recordId;
    private Integer score;
    private String adviceText;
    private String ruleCode;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    private String capStyle;
    private String capColor;
    private String coatStyle;
    private String coatColor;
    private String trousersColor;
    private String shoesStyle;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime triggerTime;
}