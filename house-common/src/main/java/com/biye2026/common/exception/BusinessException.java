package com.biye2026.common.exception;

import com.biye2026.common.core.domain.ResultCode;

/**
 * 业务异常。Service 层通过 throw new BusinessException("...") 中断流程，
 * 由 GlobalExceptionHandler 统一转换为 Result.error。
 */
public class BusinessException extends RuntimeException {

    private Integer code;

    public BusinessException(String message) {
        super(message);
        this.code = ResultCode.ERROR.getCode();
    }

    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    public Integer getCode() {
        return code;
    }
}