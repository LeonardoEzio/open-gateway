package com.hf.openapi.gateway.support;

import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 构建网关真实转发目标地址。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
@Component
public class RouteTargetUriBuilder {

    public static final String ROUTE_TYPE_HTTP = "HTTP";
    public static final String ROUTE_TYPE_LB = "LB";
    private static final String HTTP_PREFIX = "http://";
    private static final String HTTPS_PREFIX = "https://";
    private static final String LB_PREFIX = "lb://";

    /**
     * 根据路由类型、目标地址、请求路径和原始 query 参数构建目标 URI。
     *
     * @param routeType 路由类型
     * @param target HTTP 路由为服务器 IP 或域名，LB 路由为服务名
     * @param requestUrl 请求路径
     * @param queryParams 原始 query 参数
     * @return 目标 URI
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    public URI build(String routeType, String target, String requestUrl, MultiValueMap<String, String> queryParams) {
        validateRoute(routeType, target, requestUrl);
        return UriComponentsBuilder.fromUriString(buildRouteUrl(routeType, target, requestUrl))
                .queryParams(buildBusinessQueryParams(queryParams))
                .build(true)
                .toUri();
    }

    private void validateRoute(String routeType, String target, String requestUrl) {
        if (routeType == null || routeType.trim().isEmpty()) {
            throw new IllegalArgumentException("路由类型不能为空");
        }
        if (target == null || target.trim().isEmpty()) {
            throw new IllegalArgumentException("路由目标不能为空");
        }
        if (requestUrl == null || requestUrl.trim().isEmpty()) {
            throw new IllegalArgumentException("请求路径不能为空");
        }
        if (ROUTE_TYPE_HTTP.equalsIgnoreCase(routeType)) {
            return;
        }
        if (ROUTE_TYPE_LB.equalsIgnoreCase(routeType)) {
            return;
        }
        throw new IllegalArgumentException("不支持的路由类型: " + routeType);
    }

    private String buildRouteUrl(String routeType, String target, String requestUrl) {
        String normalizedTarget = target.trim();
        String normalizedRequestUrl = normalizeRequestUrl(requestUrl);
        if (ROUTE_TYPE_HTTP.equalsIgnoreCase(routeType)) {
            if (!normalizedTarget.startsWith(HTTP_PREFIX) && !normalizedTarget.startsWith(HTTPS_PREFIX)) {
                normalizedTarget = HTTP_PREFIX + normalizedTarget;
            }
            return removeTrailingSlash(normalizedTarget) + normalizedRequestUrl;
        }
        if (normalizedTarget.startsWith(LB_PREFIX)) {
            normalizedTarget = normalizedTarget.substring(LB_PREFIX.length());
        }
        return LB_PREFIX + removeTrailingSlash(normalizedTarget) + normalizedRequestUrl;
    }

    private String normalizeRequestUrl(String requestUrl) {
        String normalizedRequestUrl = requestUrl.trim();
        return normalizedRequestUrl.startsWith("/") ? normalizedRequestUrl : "/" + normalizedRequestUrl;
    }

    private String removeTrailingSlash(String text) {
        if (text.endsWith("/")) {
            return text.substring(0, text.length() - 1);
        }
        return text;
    }

    private MultiValueMap<String, String> buildBusinessQueryParams(MultiValueMap<String, String> queryParams) {
        MultiValueMap<String, String> businessQueryParams = new LinkedMultiValueMap<>();
        if (queryParams == null) {
            return businessQueryParams;
        }
        for (Map.Entry<String, List<String>> entry : queryParams.entrySet()) {
            if (!PublicQueryParam.isPublicParam(entry.getKey())) {
                businessQueryParams.put(entry.getKey(), new ArrayList<>(entry.getValue()));
            }
        }
        return businessQueryParams;
    }
}
