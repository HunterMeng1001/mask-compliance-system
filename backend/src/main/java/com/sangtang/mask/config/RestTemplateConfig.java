package com.sangtang.mask.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

/**
 * 调用盒子 /api/json 用的 RestTemplate；盒子响应慢时避免默认无限等待。
 */
@Configuration
public class RestTemplateConfig {

    @Bean
    public RestTemplate restTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);    // 建连超时 5s
        factory.setReadTimeout(15000);      // 读取超时 15s（1037 单页最多 50 条）
        return new RestTemplate(factory);
    }
}