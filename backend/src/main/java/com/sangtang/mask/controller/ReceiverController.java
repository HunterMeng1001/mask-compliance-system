package com.sangtang.mask.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sangtang.mask.config.BoxProperties;
import com.sangtang.mask.service.PushReceiverService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

/**
 * 接收盒子 Web「数据推送」的 POST：multipart/form-data，字段 key、json、snap、snap_frame、img。
 * msg_id=775 心跳直接回 ok；msg_id=774 布控结果解析入库；key 必须等于 box.push-key（KEY）。
 * 与盒子 Web「系统设置 → 数据推送」里填的 Http_Url（http://192.168.1.204:8099/receiver）对应。
 */
@Slf4j
@RestController
@RequiredArgsConstructor
public class ReceiverController {

    private final BoxProperties props;
    private final PushReceiverService pushService;
    private final ObjectMapper objectMapper;

    /** 盒子 774/775 推送入口 */
    @PostMapping("/receiver")
    public Map<String, Object> receive(@RequestParam("key") String key,
                                       @RequestParam("json") String json,
                                       @RequestParam(value = "snap", required = false) MultipartFile snap,
                                       @RequestParam(value = "snap_frame", required = false) MultipartFile snapFrame,
                                       @RequestParam(value = "img", required = false) MultipartFile img) {
        // 1) 校验 Http_Key
        if (!props.getPushKey().equals(key)) {
            log.warn("盒子推送 key 校验失败: {}", key);
            return reply(401, "key error");
        }
        try {
            Map<String, Object> payload = objectMapper.readValue(json, Map.class);
            String msgId = String.valueOf(payload.get("msg_id"));
            // 2) 775 心跳：只回 ok，不入库
            if ("775".equals(msgId)) {
                log.debug("收到盒子心跳: {}", payload.get("data"));
                return reply(0, "heartbeat ok");
            }
            // 3) 774 布控结果：解析 data 入库 + 图片落盘
            if ("774".equals(msgId)) {
                pushService.save(payload, snap, snapFrame, img);
            }
            return reply(0, "ok");
        } catch (Exception ex) {
            log.error("处理盒子推送失败", ex);
            return reply(500, String.valueOf(ex.getMessage()));
        }
    }

    /** 组装给盒子看的响应（盒子只关心 HTTP 200 + code=0） */
    private Map<String, Object> reply(int code, String msg) {
        Map<String, Object> map = new HashMap<>();
        map.put("code", code);
        map.put("msg", msg);
        return map;
    }
}