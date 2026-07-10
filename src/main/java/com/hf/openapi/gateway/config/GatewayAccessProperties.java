package com.hf.openapi.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 对外网关访问配置。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
@ConfigurationProperties(prefix = "openapi.gateway")
public class GatewayAccessProperties {

    /**
     * 时间戳允许偏差，单位秒。
     */
    private long timestampAllowedSkewSeconds = 300L;

    /**
     * 日志输出前需要脱敏的敏感字段名称。
     */
    private List<String> sensitiveFields = new ArrayList<>(Arrays.asList(
            "password", "pwd", "token", "accessToken", "refreshToken", "secret", "clientSecret",
            "mobile", "phone", "idCard"
    ));

    public long getTimestampAllowedSkewSeconds() {
        return timestampAllowedSkewSeconds;
    }

    public void setTimestampAllowedSkewSeconds(long timestampAllowedSkewSeconds) {
        this.timestampAllowedSkewSeconds = timestampAllowedSkewSeconds;
    }

    public List<String> getSensitiveFields() {
        return sensitiveFields;
    }

    public void setSensitiveFields(List<String> sensitiveFields) {
        this.sensitiveFields = sensitiveFields;
    }

}
