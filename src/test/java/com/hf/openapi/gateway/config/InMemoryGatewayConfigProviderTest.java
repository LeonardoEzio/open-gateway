package com.hf.openapi.gateway.config;

import com.hf.openapi.gateway.security.SignatureAlgorithm;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InMemoryGatewayConfigProviderTest {

    private final InMemoryGatewayConfigProvider provider = new InMemoryGatewayConfigProvider();

    @Test
    void returnsMockClientConfig() {
        StepVerifier.create(provider.findClient("demo-client"))
                .assertNext(client -> {
                    assertEquals("demo-client", client.getClientId());
                    assertEquals("demo-secret", client.getClientSecret());
                    assertEquals(SignatureAlgorithm.MD5, client.getAlgorithm());
                })
                .verifyComplete();
    }

    @Test
    void returnsMockHttpRouteConfig() {
        StepVerifier.create(provider.findRoute("demo-client", "demo.echo"))
                .assertNext(route -> {
                    assertEquals("demo.echo", route.getMethod());
                    assertEquals("HTTP", route.getRouteType());
                    assertEquals("http://127.0.0.1:19090", route.getTarget());
                    assertEquals("/echo", route.getRequestUrl());
                })
                .verifyComplete();
    }

    @Test
    void returnsMockLoadBalancedRouteConfig() {
        StepVerifier.create(provider.findRoute("demo-client", "demo.internal.echo"))
                .assertNext(route -> {
                    assertEquals("demo.internal.echo", route.getMethod());
                    assertEquals("LB", route.getRouteType());
                    assertEquals("openapi-service", route.getTarget());
                    assertEquals("/internal/echo", route.getRequestUrl());
                })
                .verifyComplete();
    }
}
