package com.hf.openapi.gateway.filter;

/**
 * 多个网关过滤器共享的 exchange 属性名称。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
public final class GatewayExchangeAttribute {

    public static final String REQUEST_BODY = "openapi.gateway.requestBody";
    public static final String CLIENT_ID = "openapi.gateway.clientId";
    public static final String METHOD = "openapi.gateway.method";
    public static final String CANONICAL_JSON = "openapi.gateway.canonicalJson";
    public static final String TARGET_URI = "openapi.gateway.targetUri";
    public static final String START_TIME = "openapi.gateway.startTime";

    private GatewayExchangeAttribute() {
    }
}
