package com.hf.openapi.gateway.exception;

/**
 * 网关错误码定义。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-09 19:34
 */
public final class GatewayErrorCode {

    /**
     * 不支持的请求内容类型。
     */
    public static final String UNSUPPORTED_MEDIA_TYPE = "UNSUPPORTED_MEDIA_TYPE";

    /**
     * 请求时间戳已过期。
     */
    public static final String TIMESTAMP_EXPIRED = "TIMESTAMP_EXPIRED";

    /**
     * 第三方应用不存在。
     */
    public static final String CLIENT_NOT_FOUND = "CLIENT_NOT_FOUND";

    /**
     * 第三方应用已禁用。
     */
    public static final String CLIENT_DISABLED = "CLIENT_DISABLED";

    /**
     * 签名验证失败。
     */
    public static final String SIGN_INVALID = "SIGN_INVALID";

    /**
     * query 与 body 存在重复业务参数。
     */
    public static final String PARAM_CONFLICT = "PARAM_CONFLICT";

    /**
     * 缺少必填公共参数。
     */
    public static final String PARAM_MISSING = "PARAM_MISSING";

    /**
     * 请求参数或请求体格式非法。
     */
    public static final String INVALID_REQUEST = "INVALID_REQUEST";

    /**
     * 开放方法路由不存在。
     */
    public static final String ROUTE_NOT_FOUND = "ROUTE_NOT_FOUND";

    /**
     * 开放方法路由类型或配置不支持。
     */
    public static final String ROUTE_TYPE_UNSUPPORTED = "ROUTE_TYPE_UNSUPPORTED";

    /**
     * 网关内部异常。
     */
    public static final String GATEWAY_ERROR = "GATEWAY_ERROR";

    /**
     * 网关缓存配置格式非法。
     */
    public static final String CONFIG_INVALID = "CONFIG_INVALID";

    /**
     * 应用未授权调用当前开放方法，预留。
     */
    public static final String METHOD_NOT_AUTHORIZED = "METHOD_NOT_AUTHORIZED";

    /**
     * 应用方法授权已禁用，预留。
     */
    public static final String METHOD_AUTH_DISABLED = "METHOD_AUTH_DISABLED";

    /**
     * 请求超过限流阈值，预留。
     */
    public static final String RATE_LIMITED = "RATE_LIMITED";

    private GatewayErrorCode() {
    }
}
