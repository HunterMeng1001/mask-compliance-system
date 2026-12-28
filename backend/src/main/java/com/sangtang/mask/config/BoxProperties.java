package com.sangtang.mask.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 盒子对接配置（application.yml 的 box.* 前缀）。
 */
@Data
@Component
@ConfigurationProperties(prefix = "box")
public class BoxProperties {

    /** 盒子 IP（192.168.1.101） */
    private String ip;
    /** 盒子 HTTP 端口（80） */
    private int port = 80;
    /** 盒子登录用户名（admin） */
    private String user;
    /** 盒子登录密码（admin123!） */
    private String pwd;
    /** 人脸抓拍通道号（实测为 2，不是 1） */
    private int channel = 2;
    /** camera 表里该通道对应的 channel_id（stat_daily 统计要用） */
    private long channelId = 1L;
    /** 盒子 Web「数据推送」里配置的 Http_Key（KEY） */
    private String pushKey;
    /** 是否开启 1037 定时拉取 */
    private boolean pullEnabled = true;
    /** 盒子 774 推送图片的本地落盘目录 */
    private String uploadDir = "./uploads";

    /** 盒子统一 API 地址：http://{ip}:{port}/api/json */
    public String apiUrl() {
        return "http://" + ip + ":" + port + "/api/json";
    }

    /** 盒子抓拍图片的下载地址：http://{ip}:{port}/ws/{snap_path} */
    public String snapUrl(String snapPath) {
        if (snapPath == null) {
            return null;
        }
        return "http://" + ip + ":" + port + "/ws/" + snapPath;
    }
}