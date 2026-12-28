package com.sangtang.mask.controller;

import com.sangtang.mask.client.BoxSessionManager;
import com.sangtang.mask.dto.R;
import com.sangtang.mask.service.CaptureSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 同步控制接口：手动触发 1037 拉取、强制刷新盒子会话（联调/演示用）。
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SyncController {

    private final CaptureSyncService syncService;
    private final BoxSessionManager sessionManager;

    /** 手动触发 1037 拉取并入库（POST /api/sync?startTime=…&endTime=…）；不传时间则拉最新（增量），返回新增条数 */
    @PostMapping("/sync")
    public R<Integer> sync(@RequestParam(required = false) String startTime,
                           @RequestParam(required = false) String endTime) {
        return R.ok(syncService.sync(startTime, endTime));
    }

    /** 手动让盒子会话失效并重新登录（联调测试用，响应不返回真实 sessionid） */
    @PostMapping("/session/refresh")
    public R<String> refresh() {
        sessionManager.invalidate();
        sessionManager.getSessionId();
        return R.ok("ok");
    }
}