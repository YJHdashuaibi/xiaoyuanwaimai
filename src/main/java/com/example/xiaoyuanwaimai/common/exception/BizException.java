package com.example.xiaoyuanwaimai.common.exception;

import com.example.xiaoyuanwaimai.common.result.ResultCode;
import lombok.Getter;

/**
 * 业务异常（NFR-11 / D-02）：携带业务错误码与可读提示，由全局异常处理器统一收敛
 */
@Getter
public class BizException extends RuntimeException {

    private final int code;

    public BizException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.code = resultCode.getCode();
    }

    public BizException(ResultCode resultCode, String message) {
        super(message);
        this.code = resultCode.getCode();
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }
}