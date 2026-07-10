package com.hf.openapi.gateway.support;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * 组装参与网关签名计算的请求参数。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
public class CanonicalParamBuilder {

    private final Map<String, Object> params = new LinkedHashMap<>();

    /**
     * 添加所有业务请求参数。
     *
     * @param source 来源参数
     * @return 当前构建器
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    public CanonicalParamBuilder putAll(Map<String, Object> source) {
        if (source != null) {
            params.putAll(source);
        }
        return this;
    }

    /**
     * 添加参与签名的公共参数。
     *
     * @param method 方法编码
     * @param timestamp 请求时间戳
     * @param nonce 可选 nonce
     * @return 当前构建器
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    public CanonicalParamBuilder putPublicSigningParams(String method, String timestamp, String nonce) {
        params.put("method", method);
        params.put("timestamp", timestamp);
        if (nonce != null && !nonce.trim().isEmpty()) {
            params.put("nonce", nonce);
        }
        return this;
    }

    /**
     * 构建按字典序排序的签名参数。
     *
     * @return 排序后的参数
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    public Map<String, Object> build() {
        return new TreeMap<>(params);
    }
}
