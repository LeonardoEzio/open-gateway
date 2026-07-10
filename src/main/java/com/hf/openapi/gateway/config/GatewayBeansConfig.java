package com.hf.openapi.gateway.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hf.openapi.gateway.security.SignatureService;
import com.hf.openapi.gateway.security.TimestampValidator;
import com.hf.openapi.gateway.support.RequestParamExtractor;
import com.hf.openapi.gateway.support.SensitiveDataMasker;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * 网关 Bean 配置。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
@Configuration
public class GatewayBeansConfig {

    /**
     * 创建签名服务。
     *
     * @param objectMapper JSON 对象映射器
     * @return 签名服务
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    @Bean
    public SignatureService signatureService(ObjectMapper objectMapper) {
        return new SignatureService(objectMapper);
    }

    /**
     * 创建请求参数提取器。
     *
     * @param objectMapper JSON 对象映射器
     * @return 请求参数提取器
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    @Bean
    public RequestParamExtractor requestParamExtractor(ObjectMapper objectMapper) {
        return new RequestParamExtractor(objectMapper);
    }

    /**
     * 创建时间戳校验器。
     *
     * @param properties 网关配置
     * @return 时间戳校验器
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    @Bean
    public TimestampValidator timestampValidator(GatewayAccessProperties properties) {
        return new TimestampValidator(Clock.systemUTC(), properties.getTimestampAllowedSkewSeconds());
    }

    /**
     * 创建敏感数据脱敏器。
     *
     * @param properties 网关配置
     * @return 敏感数据脱敏器
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    @Bean
    public SensitiveDataMasker sensitiveDataMasker(GatewayAccessProperties properties) {
        return new SensitiveDataMasker(properties.getSensitiveFields());
    }

    /**
     * 提供兜底路由，便于全局过滤器动态设置真实目标地址。
     *
     * @param builder 路由构建器
     * @return 路由定位器
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    @Bean
    public RouteLocator externalGatewayRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("external-open-gateway", route -> route.path("/**").uri("http://127.0.0.1"))
                .build();
    }
}
