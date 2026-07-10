package com.hf.openapi.gateway.config;

import com.hf.openapi.gateway.security.SignatureAlgorithm;

import java.io.Serializable;

/**
 * Redis 中缓存的第三方应用配置。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
public class ExternalClientConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 第三方应用标识。
     */
    private String clientId;

    /**
     * 第三方应用密钥。
     */
    private String clientSecret;

    /**
     * 签名算法。
     */
    private SignatureAlgorithm algorithm = SignatureAlgorithm.MD5;

    /**
     * 是否启用。
     */
    private boolean enabled;

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getClientSecret() {
        return clientSecret;
    }

    public void setClientSecret(String clientSecret) {
        this.clientSecret = clientSecret;
    }

    public SignatureAlgorithm getAlgorithm() {
        return algorithm;
    }

    public void setAlgorithm(SignatureAlgorithm algorithm) {
        this.algorithm = algorithm;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
