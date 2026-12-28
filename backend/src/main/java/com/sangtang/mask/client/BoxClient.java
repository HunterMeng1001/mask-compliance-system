package com.sangtang.mask.client;

import com.sangtang.mask.config.BoxProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

/**
 * 盒子 /api/json 统一调用：自动带 Header sessionid；code=0 成功；-141 表示会话失效，重登后重试一次。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BoxClient {

    private final RestTemplate rest;
    private final BoxSessionManager session;
    private final BoxProperties props;

    /**
     * 发送 JSON 请求，返回盒子响应（{code,data,msg}）。
     * 最多尝试 2 次：第一次遇到 -141 时清会话重登后再发一次。
     */
    public Map<String, Object> post(Map<String, Object> body) {
        for (int attempt = 1; attempt <= 2; attempt++) {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("sessionid", session.getSessionId());        // 文档要求 Header 名是小写 sessionid

            ResponseEntity<Map> resp = rest.exchange(props.apiUrl(), HttpMethod.POST,
                    new HttpEntity<>(body, headers), Map.class);
            Map<String, Object> result = resp.getBody();

            // 会话失效：清缓存进入下一轮重试（getSessionId 会触发重新登录）
            if (result != null && Integer.valueOf(-141).equals(result.get("code"))) {
                log.warn("盒子会话失效(-141)，重新登录后重试，msg_id={}", body.get("msg_id"));
                session.invalidate();
                continue;
            }
            // 其它非 0 结果直接抛业务异常
            if (result == null || !Integer.valueOf(0).equals(result.get("code"))) {
                throw new IllegalStateException("盒子接口失败: msg_id=" + body.get("msg_id")
                        + ", " + (result == null ? "无响应" : result.get("msg")));
            }
            return result;
        }
        throw new IllegalStateException("盒子请求重试失败");
    }

    /**
     * 1037 人脸抓拍图片条件查询
     *
     * @param startNo   起始序号，从 1 开始
     * @param qryLen    每页条数，最大 50
     * @param startTime 开始时间 yyyy-MM-dd HH:mm:ss（与 stopTime 成对传）
     * @param stopTime  结束时间 yyyy-MM-dd HH:mm:ss
     * @return 响应的 data 部分（含 record / result_num / total_num）
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> queryFaceCaptures(int startNo, int qryLen, String startTime, String stopTime) {
        Map<String, Object> body = new HashMap<>();
        body.put("msg_id", "1037");
        body.put("channel", props.getChannel());      // 实测通道 2
        body.put("start_no", startNo);
        body.put("qry_len", qryLen);
        if (startTime != null && stopTime != null) {  // 时间条件必须成对出现
            body.put("start_time", startTime);
            body.put("stop_time", stopTime);
        }
        Map<String, Object> result = post(body);
        return (Map<String, Object>) result.get("data");
    }
}