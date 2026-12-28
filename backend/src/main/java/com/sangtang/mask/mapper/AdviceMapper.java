package com.sangtang.mask.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sangtang.mask.dto.OutfitVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 穿搭建议 Mapper：outfit_advice 的写入/查询，联 capture_record 与 advice_rule 带出展示字段。
 */
@Mapper
public interface AdviceMapper {

    /** 按规则编码查 rule_id（规则文案也在 advice_rule 表里维护） */
    @Select("SELECT rule_id FROM advice_rule WHERE rule_code = #{code} LIMIT 1")
    Long findRuleIdByCode(@Param("code") String code);

    /** 某条抓拍是否已生成过建议（1 条抓拍最多 1 条建议） */
    @Select("SELECT COUNT(*) FROM outfit_advice WHERE record_id = #{recordId}")
    int countByRecord(@Param("recordId") long recordId);

    /** 写入一条穿搭建议；ruleId 允许为空（规则表里没有对应编码时） */
    @Insert("INSERT INTO outfit_advice(record_id, rule_id, score, advice_text) "
            + "VALUES(#{recordId}, #{ruleId}, #{score}, #{adviceText})")
    int insertAdvice(@Param("recordId") long recordId,
                     @Param("ruleId") Long ruleId,
                     @Param("score") int score,
                     @Param("adviceText") String adviceText);

    /** 按 recordId 查建议（联抓拍记录带出帽型/上装颜色/抓拍时间，联规则带出 rule_code） */
    @Select("SELECT a.advice_id, a.record_id, a.score, a.advice_text, ru.rule_code, a.create_time, "
            + "r.cap_style, r.cap_color, r.coat_style, r.coat_color, r.trousers_color, r.shoes_style, r.trigger_time "
            + "FROM outfit_advice a JOIN capture_record r ON r.record_id = a.record_id "
            + "LEFT JOIN advice_rule ru ON ru.rule_id = a.rule_id "
            + "WHERE a.record_id = #{recordId} LIMIT 1")
    OutfitVO selectByRecord(@Param("recordId") long recordId);

    /** 建议分页列表，按 advice_id 倒序（即最新抓拍在前） */
    @Select("SELECT a.advice_id, a.record_id, a.score, a.advice_text, ru.rule_code, a.create_time, "
            + "r.cap_style, r.cap_color, r.coat_style, r.coat_color, r.trousers_color, r.shoes_style, r.trigger_time "
            + "FROM outfit_advice a JOIN capture_record r ON r.record_id = a.record_id "
            + "LEFT JOIN advice_rule ru ON ru.rule_id = a.rule_id "
            + "ORDER BY a.advice_id DESC")
    IPage<OutfitVO> pageAdvice(Page<OutfitVO> page);

    /** 找出还没有穿搭建议的抓拍记录（批量生成用） */
    @Select("SELECT r.record_id FROM capture_record r "
            + "LEFT JOIN outfit_advice o ON o.record_id = r.record_id "
            + "WHERE o.advice_id IS NULL ORDER BY r.record_id")
    List<Long> selectRecordIdsWithoutAdvice();
}