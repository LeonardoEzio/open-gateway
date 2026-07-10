package com.hf.openapi.gateway.filter;

import com.hf.openapi.gateway.config.ExternalClientConfig;
import com.hf.openapi.gateway.config.GatewayConfigProvider;
import com.hf.openapi.gateway.exception.GatewayAccessException;
import com.hf.openapi.gateway.exception.GatewayErrorCode;
import com.hf.openapi.gateway.security.SignatureService;
import com.hf.openapi.gateway.security.TimestampValidator;
import com.hf.openapi.gateway.support.CanonicalParamBuilder;
import com.hf.openapi.gateway.support.PublicQueryParam;
import com.hf.openapi.gateway.support.RequestParamExtractor;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.core.io.buffer.DefaultDataBufferFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 校验公共 query 参数和第三方请求签名。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
@Component
public class SignatureVerificationFilter implements GlobalFilter, Ordered {

    private static final int FILTER_ORDER = Ordered.HIGHEST_PRECEDENCE + 10;
    private static final DefaultDataBufferFactory BUFFER_FACTORY = new DefaultDataBufferFactory();

    private final GatewayConfigProvider gatewayConfigProvider;
    private final SignatureService signatureService;
    private final TimestampValidator timestampValidator;
    private final RequestParamExtractor requestParamExtractor;

    public SignatureVerificationFilter(GatewayConfigProvider gatewayConfigProvider, SignatureService signatureService, TimestampValidator timestampValidator, RequestParamExtractor requestParamExtractor) {
        this.gatewayConfigProvider = gatewayConfigProvider;
        this.signatureService = signatureService;
        this.timestampValidator = timestampValidator;
        this.requestParamExtractor = requestParamExtractor;
    }

    @Override
    public int getOrder() {
        return FILTER_ORDER;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        if (isMultipart(request)) {
            throw new GatewayAccessException(GatewayErrorCode.UNSUPPORTED_MEDIA_TYPE, "File upload is not supported by external gateway", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }
        return readBody(request).flatMap(body -> verifyAndContinue(exchange, chain, body));
    }

    private Mono<Void> verifyAndContinue(ServerWebExchange exchange, GatewayFilterChain chain, byte[] body) {
        ServerHttpRequest request = exchange.getRequest();
        MultiValueMap<String, String> queryParams = request.getQueryParams();
        String clientId = requiredQueryParam(queryParams, PublicQueryParam.CLIENT_ID);
        String method = requiredQueryParam(queryParams, PublicQueryParam.METHOD);
        String timestamp = requiredQueryParam(queryParams, PublicQueryParam.TIMESTAMP);
        String sign = requiredQueryParam(queryParams, PublicQueryParam.SIGN);
        String nonce = queryParams.getFirst(PublicQueryParam.NONCE);

        if (!timestampValidator.isValid(timestamp)) {
            throw new GatewayAccessException(GatewayErrorCode.TIMESTAMP_EXPIRED, "Timestamp is expired", HttpStatus.UNAUTHORIZED);
        }

        return gatewayConfigProvider.findClient(clientId).switchIfEmpty(Mono.error(new GatewayAccessException(GatewayErrorCode.CLIENT_NOT_FOUND, "Client not found", HttpStatus.UNAUTHORIZED))).flatMap(client -> verifyClientAndContinue(exchange, chain, body, client, clientId, method, timestamp, nonce, sign));
    }

    private Mono<Void> verifyClientAndContinue(ServerWebExchange exchange, GatewayFilterChain chain, byte[] body, ExternalClientConfig client, String clientId, String method, String timestamp, String nonce, String sign) {
        if (!client.isEnabled()) {
            throw new GatewayAccessException(GatewayErrorCode.CLIENT_DISABLED, "Client is disabled", HttpStatus.FORBIDDEN);
        }
        Map<String, Object> businessParams = collectBusinessParams(exchange.getRequest(), body);
        Map<String, Object> canonicalParams = new CanonicalParamBuilder().putAll(businessParams).putPublicSigningParams(method, timestamp, nonce).build();
        String canonicalJson = signatureService.toCanonicalJson(canonicalParams);
        if (!signatureService.verify(client.getAlgorithm(), client.getClientSecret(), canonicalJson, sign)) {
            throw new GatewayAccessException(GatewayErrorCode.SIGN_INVALID, "Invalid signature", HttpStatus.UNAUTHORIZED);
        }

        ServerHttpRequest cachedRequest = decorateRequestBody(exchange.getRequest(), body);
        ServerWebExchange verifiedExchange = exchange.mutate().request(cachedRequest).build();
        verifiedExchange.getAttributes().put(GatewayExchangeAttribute.REQUEST_BODY, body);
        verifiedExchange.getAttributes().put(GatewayExchangeAttribute.CLIENT_ID, clientId);
        verifiedExchange.getAttributes().put(GatewayExchangeAttribute.METHOD, method);
        verifiedExchange.getAttributes().put(GatewayExchangeAttribute.CANONICAL_JSON, canonicalJson);
        return chain.filter(verifiedExchange);
    }

    private Map<String, Object> collectBusinessParams(ServerHttpRequest request, byte[] body) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.putAll(requestParamExtractor.extractBusinessQueryParams(request.getQueryParams()));
        Map<String, Object> bodyParams = requestParamExtractor.extractBodyParams(request.getHeaders().getContentType(), body);
        for (String bodyKey : bodyParams.keySet()) {
            if (params.containsKey(bodyKey)) {
                throw new GatewayAccessException(GatewayErrorCode.PARAM_CONFLICT, "Duplicated query and body parameter: " + bodyKey, HttpStatus.BAD_REQUEST);
            }
        }
        params.putAll(bodyParams);
        return params;
    }

    private ServerHttpRequest decorateRequestBody(ServerHttpRequest request, byte[] body) {
        return new ServerHttpRequestDecorator(request) {
            @Override
            public Flux<DataBuffer> getBody() {
                return Flux.defer(() -> Mono.just(BUFFER_FACTORY.wrap(body)));
            }
        };
    }

    private String requiredQueryParam(MultiValueMap<String, String> queryParams, String name) {
        String value = queryParams.getFirst(name);
        if (value == null || value.trim().isEmpty()) {
            throw new GatewayAccessException(GatewayErrorCode.PARAM_MISSING, "Missing required query parameter: " + name, HttpStatus.BAD_REQUEST);
        }
        return value;
    }

    private Mono<byte[]> readBody(ServerHttpRequest request) {
        return DataBufferUtils.join(request.getBody()).map(dataBuffer -> {
            byte[] bytes = new byte[dataBuffer.readableByteCount()];
            dataBuffer.read(bytes);
            DataBufferUtils.release(dataBuffer);
            return bytes;
        }).switchIfEmpty(Mono.just(new byte[0]));
    }

    private boolean isMultipart(ServerHttpRequest request) {
        MediaType contentType = request.getHeaders().getContentType();
        return contentType != null && MediaType.MULTIPART_FORM_DATA.isCompatibleWith(contentType);
    }
}
