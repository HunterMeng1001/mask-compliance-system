package com.sangtang.mask.client;

import com.sangtang.mask.config.BoxProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

/**
 * 盒子登录会话管理：msg_id=257 登录，缓存 session_id（双检锁 + volatile 保证并发安全），
 * 25 分钟自动刷新（盒子 30 分钟无操作失效），避免反复登录触发验证码/锁定。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BoxSessionManager {

    /** 盒子 30 分钟无操作失效，提前 5 分钟刷新 */
    private static final long TTL_MS = 25 * 60 * 1000L;

    private final BoxProperties props;
    private final RestTemplate rest;

    private final Object lock = new Object();
    /** 当前会话 ID（请求 Header 用 sessionid 携带） */
    private volatile String sessionId;
    /** 过期时间戳（毫秒） */
    private volatile long expireAt;

    /** 取会话 ID：未过期直接用，过期/为空则登录后返回 */
    public String getSessionId() {
        if (sessionId != null && System.currentTimeMillis() < expireAt) {
            return sessionId;
        }
        synchronized (lock) {                    // 双重检查，避免并发重复登录
            if (sessionId == null || System.currentTimeMillis() >= expireAt) {
                login();
            }
            return sessionId;
        }
    }

    /** 会话是否还有效 */
    public boolean isAlive() {
        return sessionId != null && System.currentTimeMillis() < expireAt;
    }

    /** 盒子返回 -141（会话失效）时清空缓存，下次请求重新登录 */
    public void invalidate() {
        sessionId = null;
        expireAt = 0L;
    }

    /** msg_id=257 用户登录；实机 data 直接是 session_id 字符串，文档写的是 {session_id: …}，两种都兼容 */
    private void login() {
        Map<String, Object> body = new HashMap<>();
        body.put("msg_id", "257");
        body.put("user_name", props.getUser());
        body.put("user_pwd", props.getPwd());

        Map<?, ?> resp = rest.postForObject(props.apiUrl(), body, Map.class);
        if (resp == null || !Integer.valueOf(0).equals(resp.get("code"))) {
            throw new IllegalStateException("盒子登录失败: " + (resp == null ? "无响应" : resp.get("msg")));
        }
        Object data = resp.get("data");
        String sid;
        if (data instanceof Map) {
            sid = String.valueOf(((Map<?, ?>) data).get("session_id"));
        } else {
            sid = String.valueOf(data);
        }
        sessionId = sid;
        expireAt = System.currentTimeMillis() + TTL_MS;
        log.info("盒子登录成功，sessionid 已缓存（{} 分钟后自动刷新）", TTL_MS / 60000);
    }
}