package com.hf.openapi.gateway.exception;

import org.springframework.http.HttpStatus;

/**
 * 网关访问校验异常。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
public class GatewayAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String code;
    private final HttpStatus status;

    public GatewayAccessException(String code, String message, HttpStatus status) {
        super(message);
        this.code = code;
        this.status = status;
    }

    public String getCode() {
        return code;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
