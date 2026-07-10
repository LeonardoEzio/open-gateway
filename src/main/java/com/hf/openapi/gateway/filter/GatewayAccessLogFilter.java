package com.hf.openapi.gateway.filter;

import com.hf.openapi.gateway.support.SensitiveDataMasker;
import org.reactivestreams.Publisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.nio.charset.StandardCharsets;

/**
 * 记录网关请求和响应日志，并在输出前进行敏感数据脱敏。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
@Component
public class GatewayAccessLogFilter implements GlobalFilter, Ordered {

    private static final Logger LOGGER = LoggerFactory.getLogger(GatewayAccessLogFilter.class);
    private static final int FILTER_ORDER = Ordered.HIGHEST_PRECEDENCE + 20;

    private final SensitiveDataMasker sensitiveDataMasker;

    public GatewayAccessLogFilter(SensitiveDataMasker sensitiveDataMasker) {
        this.sensitiveDataMasker = sensitiveDataMasker;
    }

    @Override
    public int getOrder() {
        return FILTER_ORDER;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long startTime = System.currentTimeMillis();
        exchange.getAttributes().put(GatewayExchangeAttribute.START_TIME, startTime);
        logRequest(exchange);
        return chain.filter(decorateResponse(exchange, startTime));
    }

    private void logRequest(ServerWebExchange exchange) {
        byte[] body = exchange.getAttributeOrDefault(GatewayExchangeAttribute.REQUEST_BODY, new byte[0]);
        String bodyText = new String(body, StandardCharsets.UTF_8);
        String clientId = exchange.getAttribute(GatewayExchangeAttribute.CLIENT_ID);
        String method = exchange.getAttribute(GatewayExchangeAttribute.METHOD);
        String canonicalJson = exchange.getAttribute(GatewayExchangeAttribute.CANONICAL_JSON);
        LOGGER.info("External gateway request clientId={}, method={}, headers={}, body={}, canonical={}", clientId, method, sensitiveDataMasker.mask(exchange.getRequest().getHeaders().toString()), sensitiveDataMasker.mask(bodyText), sensitiveDataMasker.mask(canonicalJson));
    }

    private ServerWebExchange decorateResponse(ServerWebExchange exchange, long startTime) {
        ServerHttpResponse response = exchange.getResponse();
        DataBufferFactory bufferFactory = response.bufferFactory();
        ServerHttpResponseDecorator decoratedResponse = new ServerHttpResponseDecorator(response) {
            @Override
            public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                if (body instanceof Flux) {
                    Flux<? extends DataBuffer> fluxBody = (Flux<? extends DataBuffer>) body;
                    return super.writeWith(fluxBody.map(dataBuffer -> {
                        byte[] content = new byte[dataBuffer.readableByteCount()];
                        dataBuffer.read(content);
                        DataBufferUtils.release(dataBuffer);
                        logResponse(exchange, response, content, startTime);
                        return bufferFactory.wrap(content);
                    }));
                }
                return super.writeWith(body);
            }
        };
        return exchange.mutate().response(decoratedResponse).build();
    }

    private void logResponse(ServerWebExchange exchange, ServerHttpResponse response, byte[] body, long startTime) {
        long cost = System.currentTimeMillis() - startTime;
        String bodyText = new String(body, StandardCharsets.UTF_8);
        URI targetUri = exchange.getAttribute(GatewayExchangeAttribute.TARGET_URI);
        LOGGER.info("External gateway response target={}, status={}, costMs={}, body={}", targetUri, response.getStatusCode(), cost, sensitiveDataMasker.mask(bodyText));
    }
}
