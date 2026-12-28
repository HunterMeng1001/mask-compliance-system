package com.sangtang.mask.service;

import com.sangtang.mask.dto.OutfitVO;
import com.sangtang.mask.entity.CaptureRecord;
import com.sangtang.mask.mapper.AdviceMapper;
import com.sangtang.mask.mapper.CaptureRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 帽饰穿搭建议规则引擎。
 * 盒子 774 人体推送实际可用的字段：cap_style（帽型）+ coat_color（上装颜色）+ st_uniform 等，
 * 没有 cap_color，因此这里用「帽型 × 上装颜色」规则生成建议。
 */
@Service
@RequiredArgsConstructor
public class OutfitService {

    /** 规则编码 → 建议文案（与 advice_rule.rule_code 对应） */
    private static final Map<String, String> RULE_TEXT = new HashMap<String, String>();
    /** 规则编码 → 协调度评分 0-100 */
    private static final Map<String, Integer> RULE_SCORE = new HashMap<String, Integer>();

    static {
        rule("CAP_SAFETY", 84, "安全帽：工装/安全场景，建议搭配反光衣并规范佩戴");
        rule("CAP_UNKNOWN", 50, "未能识别帽饰，建议正对镜头重拍以获取穿搭建议");
        rule("CAP_NONE_NEUTRAL", 80, "未佩戴帽饰；上装为黑白灰中性色，可搭配棒球帽或渔夫帽增加层次，黑白灰帽款最百搭");
        rule("CAP_NONE_COLOR", 72, "未佩戴帽饰；上装颜色较亮，建议搭配黑/白/灰帽款平衡色彩");
        rule("CAP_NONE_UNKNOWN", 66, "未佩戴帽饰；未能识别上装颜色，建议选择黑白灰百搭帽款");
        rule("CAP_BASEBALL_NEUTRAL", 90, "棒球帽 + 黑白灰上装：运动休闲风，协调度高");
        rule("CAP_BASEBALL_COLOR", 76, "棒球帽 + 彩色上装：撞色较有个性，下装建议黑白灰呼应");
        rule("CAP_BASEBALL_UNKNOWN", 70, "棒球帽；未能识别上装颜色，建议搭配黑白灰上装更协调");
        rule("CAP_HAT_NEUTRAL", 86, "渔夫帽/礼帽 + 黑白灰上装：风格统一，搭配协调");
        rule("CAP_HAT_COLOR", 74, "渔夫帽/礼帽 + 彩色上装：注意上下装色彩呼应");
        rule("CAP_HAT_UNKNOWN", 70, "渔夫帽/礼帽；未能识别上装颜色，建议搭配素色上装");
    }

    private static void rule(String code, int score, String text) {
        RULE_TEXT.put(code, text);
        RULE_SCORE.put(code, score);
    }

    private final AdviceMapper adviceMapper;
    private final CaptureRecordMapper recordMapper;

    /** 单条生成：已有建议直接返回，没有则按规则生成并落库 */
    @Transactional
    public OutfitVO generate(long recordId) {
        OutfitVO existing = adviceMapper.selectByRecord(recordId);
        if (existing != null) {
            return existing;
        }
        CaptureRecord rec = recordMapper.selectById(recordId);
        if (rec == null) {
            return null;
        }
        String code = decideRule(rec);
        Integer score = RULE_SCORE.get(code);
        adviceMapper.insertAdvice(recordId, adviceMapper.findRuleIdByCode(code),
                score == null ? 0 : score, RULE_TEXT.get(code));
        return adviceMapper.selectByRecord(recordId);
    }

    /** 批量给尚无建议的抓拍记录生成穿搭建议，返回生成条数 */
    @Transactional
    public int generateAll() {
        List<Long> ids = adviceMapper.selectRecordIdsWithoutAdvice();
        int count = 0;
        for (Long id : ids) {
            if (id == null) {
                continue;
            }
            CaptureRecord rec = recordMapper.selectById(id);
            if (rec == null) {
                continue;
            }
            String code = decideRule(rec);
            Integer score = RULE_SCORE.get(code);
            adviceMapper.insertAdvice(id, adviceMapper.findRuleIdByCode(code),
                    score == null ? 0 : score, RULE_TEXT.get(code));
            count++;
        }
        return count;
    }

    /**
     * 帽型 × 上装颜色 → 规则编码。
     * 优先级：安全帽 > 帽型未知 > 无帽 > 棒球帽 > 其它帽型（渔夫帽/礼帽等）；每档再按上装颜色分 中性色/彩色/未识别。
     */
    String decideRule(CaptureRecord rec) {
        String cap = rec.getCapStyle();
        String coat = rec.getCoatColor();

        if (cap != null && cap.contains("hard_hat")) {   // 实测安全帽取值 st_hard_hat
            return "CAP_SAFETY";
        }
        if (cap == null || cap.endsWith("agnostic")) {   // 实测出现 cap_style_agnostic（无法判断）
            return "CAP_UNKNOWN";
        }

        Boolean neutral = null;   // 上装颜色：true 中性色 / false 彩色 / null 未识别
        if (coat != null) {
            neutral = "black".equals(coat) || "white".equals(coat) || "gray".equals(coat);
        }

        if ("hat_style_type_none".equals(cap)) {
            if (neutral == null) {
                return "CAP_NONE_UNKNOWN";
            }
            return neutral ? "CAP_NONE_NEUTRAL" : "CAP_NONE_COLOR";
        }
        if ("cap".equals(cap)) {
            if (neutral == null) {
                return "CAP_BASEBALL_UNKNOWN";
            }
            return neutral ? "CAP_BASEBALL_NEUTRAL" : "CAP_BASEBALL_COLOR";
        }
        // bonnet / bucket_hat 等其它帽型
        if (neutral == null) {
            return "CAP_HAT_UNKNOWN";
        }
        return neutral ? "CAP_HAT_NEUTRAL" : "CAP_HAT_COLOR";
    }
}