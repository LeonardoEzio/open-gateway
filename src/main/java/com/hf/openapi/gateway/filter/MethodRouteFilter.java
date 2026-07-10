package com.hf.openapi.gateway.filter;

import com.hf.openapi.gateway.config.GatewayConfigProvider;
import com.hf.openapi.gateway.config.MethodRouteConfig;
import com.hf.openapi.gateway.exception.GatewayAccessException;
import com.hf.openapi.gateway.exception.GatewayErrorCode;
import com.hf.openapi.gateway.support.RouteTargetUriBuilder;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;

import static org.springframework.cloud.gateway.filter.RouteToRequestUrlFilter.ROUTE_TO_URL_FILTER_ORDER;
import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR;
import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.addOriginalRequestUrl;

/**
 * 从 Redis 缓存解析方法路由配置，并设置网关真实转发地址。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
@Component
public class MethodRouteFilter implements GlobalFilter, Ordered {

    private static final int FILTER_ORDER = ROUTE_TO_URL_FILTER_ORDER + 1;

    private final GatewayConfigProvider gatewayConfigProvider;
    private final RouteTargetUriBuilder routeTargetUriBuilder;

    public MethodRouteFilter(GatewayConfigProvider gatewayConfigProvider,
                             RouteTargetUriBuilder routeTargetUriBuilder) {
        this.gatewayConfigProvider = gatewayConfigProvider;
        this.routeTargetUriBuilder = routeTargetUriBuilder;
    }

    @Override
    public int getOrder() {
        return FILTER_ORDER;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String clientId = exchange.getAttribute(GatewayExchangeAttribute.CLIENT_ID);
        String method = exchange.getAttribute(GatewayExchangeAttribute.METHOD);
        return gatewayConfigProvider.findRoute(clientId, method)
                .switchIfEmpty(Mono.error(new GatewayAccessException(GatewayErrorCode.METHOD_NOT_AUTHORIZED,
                        "Method is not authorized", HttpStatus.FORBIDDEN)))
                .flatMap(route -> routeAndContinue(exchange, chain, route));
    }

    private Mono<Void> routeAndContinue(ServerWebExchange exchange, GatewayFilterChain chain, MethodRouteConfig route) {
        if (!route.isEnabled()) {
            throw new GatewayAccessException(GatewayErrorCode.METHOD_AUTH_DISABLED, "Method auth is disabled",
                    HttpStatus.FORBIDDEN);
        }
        URI targetUri;
        try {
            targetUri = routeTargetUriBuilder.build(route.getRouteType(), route.getTarget(), route.getRequestUrl(),
                    exchange.getRequest().getQueryParams());
        } catch (IllegalArgumentException e) {
            throw new GatewayAccessException(GatewayErrorCode.ROUTE_TYPE_UNSUPPORTED, e.getMessage(),
                    HttpStatus.BAD_REQUEST);
        }

        ServerHttpRequest routedRequest = exchange.getRequest().mutate()
                .uri(targetUri)
                .headers(this::removeHopByHopHeaders)
                .build();

        ServerWebExchange routedExchange = exchange.mutate().request(routedRequest).build();
        addOriginalRequestUrl(routedExchange, exchange.getRequest().getURI());
        routedExchange.getAttributes().put(GATEWAY_REQUEST_URL_ATTR, targetUri);
        routedExchange.getAttributes().put(GatewayExchangeAttribute.TARGET_URI, targetUri);
        return chain.filter(routedExchange);
    }

    private void removeHopByHopHeaders(HttpHeaders headers) {
        headers.remove(HttpHeaders.HOST);
        headers.remove(HttpHeaders.CONTENT_LENGTH);
        headers.remove(HttpHeaders.TRANSFER_ENCODING);
        headers.remove(HttpHeaders.CONNECTION);
        headers.remove(HttpHeaders.UPGRADE);
    }

}
