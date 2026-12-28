package com.sangtang.mask.task;

import com.sangtang.mask.config.BoxProperties;
import com.sangtang.mask.service.CaptureSyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 定时拉取任务：每 60 秒增量拉取一次 1037 人脸抓拍（启动 15 秒后第一次执行）。
 * 与盒子 774 推送互为补充：推送断网会丢数据，定时拉取做兜底；两边靠 snap_id 去重不冲突。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CaptureSyncTask {

    private final CaptureSyncService syncService;
    private final BoxProperties props;

    @Scheduled(initialDelay = 15_000, fixedDelay = 60_000)
    public void pull() {
        if (!props.isPullEnabled()) {          // 可在 yml 里 box.pull-enabled=false 关闭
            return;
        }
        try {
            syncService.sync(null, null);      // 不带时间条件：从最新一页开始拉，遇到已存在记录即止
        } catch (Exception e) {
            // 盒子离线/超时只记日志，不影响接口服务
            log.error("定时同步盒子抓拍失败: {}", e.getMessage());
        }
    }
}