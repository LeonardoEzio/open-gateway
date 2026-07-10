package com.hf.openapi.gateway.config;

import com.hf.openapi.gateway.security.SignatureAlgorithm;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

/**
 * 基于内存 mock 的网关配置读取器，用于未接入 Redis 时本地联调。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
@Component
@ConditionalOnProperty(prefix = "openapi.gateway.config", name = "source", havingValue = "memory", matchIfMissing = true)
public class InMemoryGatewayConfigProvider implements GatewayConfigProvider {

    private final Map<String, ExternalClientConfig> clients = new HashMap<>();
    private final Map<String, MethodRouteConfig> routes = new HashMap<>();

    public InMemoryGatewayConfigProvider() {
        clients.put("demo-client", buildClient("demo-client", "demo-secret", SignatureAlgorithm.MD5, true));
        clients.put("demo-sha256-client", buildClient("demo-sha256-client", "demo-secret", SignatureAlgorithm.SHA256, true));
        clients.put("demo-hmac-client", buildClient("demo-hmac-client", "demo-secret", SignatureAlgorithm.HMAC_SHA256, true));
        routes.put("demo.echo", buildRoute("demo.echo", "HTTP", "http://127.0.0.1:19090", "/echo"));
        routes.put("iot.device.page", buildRoute("iot.device.page", "HTTP", "https://api.example.com",
                "/api/man/device/product/page"));
        routes.put("iot.product.add", buildRoute("iot.product.add", "HTTP", "https://api.example.com",
                "/api/man/device/product/add"));
        routes.put("demo.internal.echo", buildRoute("demo.internal.echo", "LB", "openapi-service", "/internal/echo"));
    }

    @Override
    public Mono<ExternalClientConfig> findClient(String clientId) {
        return Mono.justOrEmpty(clients.get(clientId));
    }

    @Override
    public Mono<MethodRouteConfig> findRoute(String clientId, String method) {
        return Mono.justOrEmpty(routes.get(method));
    }

    private ExternalClientConfig buildClient(String clientId, String clientSecret, SignatureAlgorithm algorithm,
                                             boolean enabled) {
        ExternalClientConfig client = new ExternalClientConfig();
        client.setClientId(clientId);
        client.setClientSecret(clientSecret);
        client.setAlgorithm(algorithm);
        client.setEnabled(enabled);
        return client;
    }

    private MethodRouteConfig buildRoute(String method, String routeType, String target, String requestUrl) {
        MethodRouteConfig route = new MethodRouteConfig();
        route.setMethod(method);
        route.setRouteType(routeType);
        route.setTarget(target);
        route.setRequestUrl(requestUrl);
        route.setEnabled(true);
        return route;
    }
}
