package com.hf.openapi.gateway.client;

import com.hf.openapi.gateway.OpenApiGatewayApplication;
import com.hf.openapi.gateway.exception.GatewayErrorCode;
import com.hf.openapi.gateway.security.SignatureAlgorithm;
import com.hf.openapi.gateway.security.SignatureService;
import com.hf.openapi.gateway.support.CanonicalParamBuilder;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@SpringBootTest(
        classes = OpenApiGatewayApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "openapi.gateway.config.source=memory")
class GatewayActualRequestTest {

    private static DisposableServer targetServer;

    @LocalServerPort
    private int gatewayPort;

    @Autowired
    private SignatureService signatureService;

    @BeforeAll
    static void startTargetServer() {
        targetServer = HttpServer.create()
                .host("127.0.0.1")
                .port(19090)
                .route(routes -> routes
                        .get("/echo", (request, response) -> response.sendString(Mono.just(request.uri())))
                        .post("/echo", (request, response) -> response.send(request.receive().retain())))
                .bindNow();
    }

    @AfterAll
    static void stopTargetServer() {
        if (targetServer != null) {
            targetServer.disposeNow();
        }
    }

    @Test
    void sendsSignedRequestThroughGatewayAndReceivesTargetResponse() {
        String clientId = "demo-client";
        String clientSecret = "demo-secret";
        String method = "demo.echo";
        String timestamp = String.valueOf(Instant.now().toEpochMilli());
        String nonce = "nonce-actual-001";
        Map<String, Object> businessParams = new LinkedHashMap<>();
        businessParams.put("deviceId", "D1001");

        String sign = buildSign(clientSecret, method, timestamp, nonce, businessParams);

        WebTestClient.bindToServer()
                .baseUrl("http://127.0.0.1:" + gatewayPort)
                .build()
                .get()
                .uri(uriBuilder -> uriBuilder.path("/open")
                        .queryParam("clientId", clientId)
                        .queryParam("method", method)
                        .queryParam("timestamp", timestamp)
                        .queryParam("nonce", nonce)
                        .queryParam("sign", sign)
                        .queryParam("deviceId", businessParams.get("deviceId"))
                        .build())
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .isEqualTo("/echo?deviceId=D1001");
    }

    @Test
    void sendsSignedPostRequestBodyThroughGatewayAndReceivesTargetResponse() {
        String clientId = "demo-client";
        String clientSecret = "demo-secret";
        String method = "demo.echo";
        String timestamp = String.valueOf(Instant.now().toEpochMilli());
        String nonce = "nonce-actual-post-001";
        Map<String, Object> businessParams = new LinkedHashMap<>();
        businessParams.put("deviceId", "D1001");
        businessParams.put("temperature", 26);
        String requestBody = "{\"deviceId\":\"D1001\",\"temperature\":26}";

        String sign = buildSign(clientSecret, method, timestamp, nonce, businessParams);

        WebTestClient.bindToServer()
                .baseUrl("http://127.0.0.1:" + gatewayPort)
                .build()
                .post()
                .uri(uriBuilder -> uriBuilder.path("/open")
                        .queryParam("clientId", clientId)
                        .queryParam("method", method)
                        .queryParam("timestamp", timestamp)
                        .queryParam("nonce", nonce)
                        .queryParam("sign", sign)
                        .build())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .isEqualTo(requestBody);
    }

    @Test
    void wrapsGatewayErrorResponseWithBusinessResponseShape() {
        String clientId = "demo-client";
        String method = "demo.echo";
        String timestamp = String.valueOf(Instant.now().toEpochMilli());
        String nonce = "nonce-invalid-sign-001";

        WebTestClient.bindToServer()
                .baseUrl("http://127.0.0.1:" + gatewayPort)
                .build()
                .get()
                .uri(uriBuilder -> uriBuilder.path("/open")
                        .queryParam("clientId", clientId)
                        .queryParam("method", method)
                        .queryParam("timestamp", timestamp)
                        .queryParam("nonce", nonce)
                        .queryParam("sign", "INVALID_SIGN")
                        .queryParam("deviceId", "D1001")
                        .build())
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.code").isEqualTo(500)
                .jsonPath("$.msgCode").isEqualTo(GatewayErrorCode.SIGN_INVALID)
                .jsonPath("$.title").doesNotExist()
                .jsonPath("$.msg").isEqualTo("Invalid signature")
                .jsonPath("$.data").doesNotExist();
    }

    private String buildSign(String clientSecret, String method, String timestamp, String nonce,
                             Map<String, Object> businessParams) {
        Map<String, Object> canonicalParams = new CanonicalParamBuilder()
                .putAll(businessParams)
                .putPublicSigningParams(method, timestamp, nonce)
                .build();
        String canonicalJson = signatureService.toCanonicalJson(canonicalParams);
        return signatureService.sign(SignatureAlgorithm.MD5, clientSecret, canonicalJson);
    }
}
