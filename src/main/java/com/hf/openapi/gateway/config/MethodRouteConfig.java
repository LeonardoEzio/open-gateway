package com.hf.openapi.gateway.config;

import java.io.Serializable;

/**
 * Redis 中缓存的开放方法路由配置。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
public class MethodRouteConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 对外方法编码。
     */
    private String method;

    /**
     * 授权是否启用。
     */
    private boolean enabled = true;

    /**
     * 路由类型，HTTP 表示外部 HTTP 请求，LB 表示内部服务调用。
     */
    private String routeType = "HTTP";

    /**
     * 路由目标，HTTP 路由配置服务器 IP 或域名，LB 路由配置服务名。
     */
    private String target;

    /**
     * 实际请求路径。
     */
    private String requestUrl;

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getRouteType() {
        return routeType;
    }

    public void setRouteType(String routeType) {
        this.routeType = routeType;
    }

    public String getTarget() {
        return target;
    }

    public void setTarget(String target) {
        this.target = target;
    }

    public String getRequestUrl() {
        return requestUrl;
    }

    public void setRequestUrl(String requestUrl) {
        this.requestUrl = requestUrl;
    }
}
