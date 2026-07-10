package com.hf.openapi.gateway.support;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RequestParamExtractorTest {

    private final RequestParamExtractor extractor = new RequestParamExtractor();

    @Test
    void extractsJsonObjectFields() {
        Map<String, Object> params = extractor.extractBodyParams(MediaType.APPLICATION_JSON,
                "{\"deviceId\":\"D1001\",\"temperature\":26}".getBytes(StandardCharsets.UTF_8));

        assertEquals("D1001", params.get("deviceId"));
        assertEquals(26, params.get("temperature"));
    }

    @Test
    void rejectsRootJsonArray() {
        assertThrows(IllegalArgumentException.class, () -> extractor.extractBodyParams(MediaType.APPLICATION_JSON,
                "[{\"deviceId\":\"D1001\"}]".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void extractsFormFields() {
        Map<String, Object> params = extractor.extractBodyParams(MediaType.APPLICATION_FORM_URLENCODED,
                "deviceId=D1001&temperature=26".getBytes(StandardCharsets.UTF_8));

        assertEquals("D1001", params.get("deviceId"));
        assertEquals("26", params.get("temperature"));
    }
}
