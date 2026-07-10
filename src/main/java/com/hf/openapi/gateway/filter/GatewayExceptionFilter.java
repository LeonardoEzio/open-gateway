package com.hf.openapi.gateway.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hf.openapi.gateway.exception.GatewayAccessException;
import com.hf.openapi.gateway.exception.GatewayErrorCode;
import com.hf.openapi.gateway.support.GatewayResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

/**
 * 将网关异常转换为统一 JSON 响应。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
@Component
public class GatewayExceptionFilter implements GlobalFilter, Ordered {

    private static final Logger LOGGER = LoggerFactory.getLogger(GatewayExceptionFilter.class);
    private static final int FILTER_ORDER = Ordered.HIGHEST_PRECEDENCE;
    private static final int GATEWAY_ERROR_CODE = 500;

    private final ObjectMapper objectMapper;

    public GatewayExceptionFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public int getOrder() {
        return FILTER_ORDER;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return chain.filter(exchange)
                .onErrorResume(GatewayAccessException.class, error -> writeGatewayError(exchange, error))
                .onErrorResume(IllegalArgumentException.class, error -> writeGatewayError(exchange, new GatewayAccessException(GatewayErrorCode.INVALID_REQUEST, error.getMessage(), HttpStatus.BAD_REQUEST)))
                .onErrorResume(error -> {
                    LOGGER.error("External gateway unexpected error", error);
                    return writeGatewayError(exchange, new GatewayAccessException(GatewayErrorCode.GATEWAY_ERROR, "External gateway error", HttpStatus.INTERNAL_SERVER_ERROR));
                });
    }

    private Mono<Void> writeGatewayError(ServerWebExchange exchange, GatewayAccessException error) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.error(error);
        }
        response.setStatusCode(error.getStatus());
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = toResponseBody(error);
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        LOGGER.warn("External gateway rejected request code={}, message={}", error.getCode(), error.getMessage());
        return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)));
    }

    private String toResponseBody(GatewayAccessException error) {
        GatewayResponse<Object> gatewayResponse = GatewayResponse.of(GATEWAY_ERROR_CODE, error.getCode(), error.getMessage(), null);
        try {
            return objectMapper.writeValueAsString(gatewayResponse);
        } catch (JsonProcessingException e) {
            LOGGER.error("Failed to serialize gateway error response", e);
            return "{\"code\":500,\"msgCode\":\"" + GatewayErrorCode.GATEWAY_ERROR + "\",\"title\":null," + "\"msg\":\"External gateway error\",\"data\":null}";
        }
    }
}
