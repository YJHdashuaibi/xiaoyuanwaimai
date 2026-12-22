package com.example.xiaoyuanwaimai.common.result;

import lombok.Data;

/**
 * 统一返回结构（接口设计文档 §1.3，D-02）
 * 字段固定：code / message / data
 */
@Data
public class Result<T> {

    /** 状态码，200 表示成功，其余见 ResultCode */
    private Integer code;

    /** 提示信息，失败时为可读错误描述 */
    private String message;

    /** 业务数据 */
    private T data;

    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.setCode(ResultCode.SUCCESS.getCode());
        result.setMessage(ResultCode.SUCCESS.getMessage());
        result.setData(data);
        return result;
    }

    public static <T> Result<T> success(String message, T data) {
        Result<T> result = new Result<>();
        result.setCode(ResultCode.SUCCESS.getCode());
        result.setMessage(message);
        result.setData(data);
        return result;
    }

    public static <T> Result<T> error(ResultCode resultCode) {
        Result<T> result = new Result<>();
        result.setCode(resultCode.getCode());
        result.setMessage(resultCode.getMessage());
        return result;
    }

    public static <T> Result<T> error(ResultCode resultCode, String message) {
        Result<T> result = new Result<>();
        result.setCode(resultCode.getCode());
        result.setMessage(message);
        return result;
    }

    /** 错误携带数据：用于"幂等返回原订单"等场景（接口设计文档 §4.10，1504 返回 data=原订单） */
    public static <T> Result<T> error(ResultCode resultCode, String message, T data) {
        Result<T> result = new Result<>();
        result.setCode(resultCode.getCode());
        result.setMessage(message);
        result.setData(data);
        return result;
    }

    public static <T> Result<T> error(int code, String message) {
        Result<T> result = new Result<>();
        result.setCode(code);
        result.setMessage(message);
        return result;
    }
}