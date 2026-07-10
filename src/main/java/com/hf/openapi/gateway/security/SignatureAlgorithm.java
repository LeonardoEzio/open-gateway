package com.hf.openapi.gateway.security;

/**
 * 对外网关支持的签名算法。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
public enum SignatureAlgorithm {

    /**
     * 使用 clientSecret 包裹规范 JSON 后计算 MD5 摘要。
     */
    MD5,

    /**
     * 使用 clientSecret 包裹规范 JSON 后计算 SHA-256 摘要。
     */
    SHA256,

    /**
     * 使用 clientSecret 作为 HMAC key 计算 HMAC-SHA256。
     */
    HMAC_SHA256
}
