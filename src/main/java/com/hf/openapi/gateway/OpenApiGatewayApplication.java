package com.hf.openapi.gateway;

import com.hf.openapi.gateway.config.GatewayAccessProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * 对外开放网关启动类。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
@SpringBootApplication
@EnableConfigurationProperties(GatewayAccessProperties.class)
public class OpenApiGatewayApplication {

    /**
     * 启动对外开放网关服务。
     *
     * @param args 启动参数
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    public static void main(String[] args) {
        SpringApplication.run(OpenApiGatewayApplication.class, args);
    }
}
