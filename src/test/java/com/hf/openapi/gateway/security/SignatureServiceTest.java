package com.hf.openapi.gateway.security;

import com.hf.openapi.gateway.support.CanonicalParamBuilder;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SignatureServiceTest {

    private final SignatureService signatureService = new SignatureService();

    @Test
    void buildCanonicalJsonSortsParamsAndAddsMethodTimestampNonce() {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("deviceId", "D1001");
        params.put("temperature", 26);

        Map<String, Object> canonicalParams = new CanonicalParamBuilder()
                .putAll(params)
                .putPublicSigningParams("bed.temperature.set", "1783500000000", "n-001")
                .build();

        assertEquals("{\"deviceId\":\"D1001\",\"method\":\"bed.temperature.set\",\"nonce\":\"n-001\",\"temperature\":26,\"timestamp\":\"1783500000000\"}",
                signatureService.toCanonicalJson(canonicalParams));
    }

    @Test
    void md5SignatureReturnsUppercaseHex() {
        String sign = signatureService.sign(SignatureAlgorithm.MD5, "secret", "{\"a\":1}");

        assertEquals("49400807043DB3FFFC18BC3887AB9E2A", sign);
    }

    @Test
    void sha256SignatureReturnsUppercaseHex() {
        String sign = signatureService.sign(SignatureAlgorithm.SHA256, "secret", "{\"a\":1}");

        assertEquals("D32722E427FC1F5E74F072665644718E463669850C5F634D27FA07608F8DD82A", sign);
    }

    @Test
    void hmacSha256SignatureReturnsUppercaseHex() {
        String sign = signatureService.sign(SignatureAlgorithm.HMAC_SHA256, "secret", "{\"a\":1}");

        assertEquals("A28741B099EDFD7A980EC79A0427C044FC623A4D0DB5632275BB3306C1820BA4", sign);
    }

    @Test
    void buildCanonicalJsonSortsNestedObjectParams() {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("z", 1);
        params.put("nullable", null);

        Map<String, Object> nested = new LinkedHashMap<>();
        nested.put("b", 2);
        nested.put("a", 1);
        params.put("nested", nested);

        List<Object> items = new ArrayList<>();
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("d", 4);
        item.put("c", 3);
        items.add(item);
        params.put("items", items);

        assertEquals("{\"items\":[{\"c\":3,\"d\":4}],\"nested\":{\"a\":1,\"b\":2},\"nullable\":null,\"z\":1}",
                signatureService.toCanonicalJson(params));
    }
}
