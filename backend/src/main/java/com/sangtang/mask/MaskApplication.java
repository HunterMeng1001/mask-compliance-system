package com.sangtang.mask;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 后端启动类。
 * 端口 8099：既要给 Vue 提供 /api/** 接口，也要接收盒子 774/775 的 /receiver 推送。
 * @EnableScheduling 开启定时任务（CaptureSyncTask 每 60s 拉取 1037 抓拍）。
 */
@SpringBootApplication
@EnableScheduling
@MapperScan("com.sangtang.mask.mapper")
public class MaskApplication {

    public static void main(String[] args) {
        SpringApplication.run(MaskApplication.class, args);
    }
}