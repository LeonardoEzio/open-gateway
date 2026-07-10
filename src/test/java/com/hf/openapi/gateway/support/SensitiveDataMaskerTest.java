package com.hf.openapi.gateway.support;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SensitiveDataMaskerTest {

    @Test
    void masksSensitiveJsonFields() {
        SensitiveDataMasker masker = new SensitiveDataMasker(Arrays.asList("password", "token", "clientSecret"));

        String masked = masker.mask("{\"username\":\"tom\",\"password\":\"123456\",\"token\":\"abc\",\"clientSecret\":\"secret\"}");

        assertTrue(masked.contains("\"username\":\"tom\""));
        assertTrue(masked.contains("\"password\":\"******\""));
        assertTrue(masked.contains("\"token\":\"******\""));
        assertTrue(masked.contains("\"clientSecret\":\"******\""));
        assertFalse(masked.contains("123456"));
        assertFalse(masked.contains("abc"));
        assertFalse(masked.contains("secret"));
    }
}
