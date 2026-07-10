package com.hf.openapi.gateway.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hf.openapi.gateway.security.SignatureAlgorithm;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RedisGatewayConfigProviderTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void deserializesClientConfigFromRedisJson() {
        RedisGatewayConfigProvider provider = new RedisGatewayConfigProvider(null, objectMapper);
        String json = "{\"clientSecret\":\"demo-secret\",\"algorithm\":\"SHA256\",\"enabled\":true}";

        ExternalClientConfig clientConfig = provider.readClientConfig(json);

        assertEquals("demo-secret", clientConfig.getClientSecret());
        assertEquals(SignatureAlgorithm.SHA256, clientConfig.getAlgorithm());
        assertTrue(clientConfig.isEnabled());
    }

    @Test
    void deserializesClientConfigFromDoubleEncodedRedisJson() {
        RedisGatewayConfigProvider provider = new RedisGatewayConfigProvider(null, objectMapper);
        String json = "\"{\\\"clientSecret\\\":\\\"demo-secret\\\",\\\"algorithm\\\":\\\"MD5\\\","
                + "\\\"enabled\\\":true}\"";

        ExternalClientConfig clientConfig = provider.readClientConfig(json);

        assertEquals("demo-secret", clientConfig.getClientSecret());
        assertEquals(SignatureAlgorithm.MD5, clientConfig.getAlgorithm());
        assertTrue(clientConfig.isEnabled());
    }

    @Test
    void deserializesMethodRouteConfigFromRedisJson() {
        RedisGatewayConfigProvider provider = new RedisGatewayConfigProvider(null, objectMapper);
        String json = "{\"enabled\":true,\"routeType\":\"HTTP\",\"target\":\"http://127.0.0.1:19090\","
                + "\"requestUrl\":\"/echo\"}";

        MethodRouteConfig routeConfig = provider.readRouteConfig(json);

        assertTrue(routeConfig.isEnabled());
        assertEquals("HTTP", routeConfig.getRouteType());
        assertEquals("http://127.0.0.1:19090", routeConfig.getTarget());
        assertEquals("/echo", routeConfig.getRequestUrl());
    }

    @Test
    void deserializesMethodRouteConfigFromDoubleEncodedRedisJson() {
        RedisGatewayConfigProvider provider = new RedisGatewayConfigProvider(null, objectMapper);
        String json = "\"{\\\"enabled\\\":true,\\\"routeType\\\":\\\"HTTP\\\","
                + "\\\"target\\\":\\\"http://127.0.0.1:19090\\\",\\\"requestUrl\\\":\\\"/echo\\\"}\"";

        MethodRouteConfig routeConfig = provider.readRouteConfig(json);

        assertTrue(routeConfig.isEnabled());
        assertEquals("HTTP", routeConfig.getRouteType());
        assertEquals("http://127.0.0.1:19090", routeConfig.getTarget());
        assertEquals("/echo", routeConfig.getRequestUrl());
    }

    @Test
    void exposesStableRedisKeys() {
        assertEquals("openapi:gateway:client:demo-client", RedisGatewayConfigProvider.clientKey("demo-client"));
        assertEquals("openapi:gateway:client-routes:demo-client", RedisGatewayConfigProvider.clientRoutesKey("demo-client"));
    }

    @Test
    void emptyClientJsonIsRejected() {
        RedisGatewayConfigProvider provider = new RedisGatewayConfigProvider(null, objectMapper);

        assertFalse(provider.tryReadClientConfig("").isPresent());
    }
}
