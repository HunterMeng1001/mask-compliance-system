package com.sangtang.mask.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 统一响应结构：{"code":0,"msg":"ok","data":...} */
@Data
@AllArgsConstructor
public class R<T> {

    private int code;
    private String msg;
    private T data;

    public static <T> R<T> ok(T data) {
        return new R<>(0, "ok", data);
    }

    public static <T> R<T> ok() {
        return new R<>(0, "ok", null);
    }

    public static <T> R<T> fail(String msg) {
        return new R<>(-1, msg, null);
    }
}