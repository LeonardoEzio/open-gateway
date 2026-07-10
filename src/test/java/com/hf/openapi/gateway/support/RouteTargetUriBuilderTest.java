package com.hf.openapi.gateway.support;

import org.junit.jupiter.api.Test;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RouteTargetUriBuilderTest {

    private final RouteTargetUriBuilder routeTargetUriBuilder = new RouteTargetUriBuilder();

    @Test
    void buildsHttpTargetUriWithoutPublicQueryParams() {
        MultiValueMap<String, String> queryParams = new LinkedMultiValueMap<>();
        queryParams.add("clientId", "demo-client");
        queryParams.add("method", "demo.echo");
        queryParams.add("timestamp", "1783500000000");
        queryParams.add("sign", "ABC");
        queryParams.add("deviceId", "D1001");

        URI uri = routeTargetUriBuilder.build("HTTP", "http://127.0.0.1:19090", "/echo", queryParams);

        assertEquals("http://127.0.0.1:19090/echo?deviceId=D1001", uri.toString());
    }

    @Test
    void buildsLoadBalancedServiceUriWithoutPublicQueryParams() {
        MultiValueMap<String, String> queryParams = new LinkedMultiValueMap<>();
        queryParams.add("clientId", "demo-client");
        queryParams.add("method", "demo.echo");
        queryParams.add("timestamp", "1783500000000");
        queryParams.add("sign", "ABC");
        queryParams.add("deviceId", "D1001");

        URI uri = routeTargetUriBuilder.build("LB", "openapi-service", "/internal/echo", queryParams);

        assertEquals("lb://openapi-service/internal/echo?deviceId=D1001", uri.toString());
    }

    @Test
    void buildsHttpTargetUriWithDefaultHttpScheme() {
        MultiValueMap<String, String> queryParams = new LinkedMultiValueMap<>();

        URI uri = routeTargetUriBuilder.build("HTTP", "127.0.0.1:19090", "echo", queryParams);

        assertEquals("http://127.0.0.1:19090/echo", uri.toString());
    }
}
