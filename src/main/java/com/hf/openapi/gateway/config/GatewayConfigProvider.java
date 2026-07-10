package com.hf.openapi.gateway.config;

import reactor.core.publisher.Mono;

/**
 * 从缓存源读取网关访问配置。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
public interface GatewayConfigProvider {

    /**
     * 根据 clientId 查询第三方应用配置。
     *
     * @param clientId 第三方应用标识
     * @return 第三方应用配置
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    Mono<ExternalClientConfig> findClient(String clientId);

    /**
     * 根据 clientId 和 method 编码查询路由配置。
     *
     * @param clientId 第三方应用标识
     * @param method 方法编码
     * @return 路由配置
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    Mono<MethodRouteConfig> findRoute(String clientId, String method);
}
