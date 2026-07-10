package com.hf.openapi.gateway.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimestampValidatorTest {

    private final Clock fixedClock = Clock.fixed(Instant.ofEpochMilli(1783500000000L), ZoneOffset.UTC);
    private final TimestampValidator timestampValidator = new TimestampValidator(fixedClock, 300);

    @Test
    void acceptsTimestampWithinFiveMinutes() {
        assertTrue(timestampValidator.isValid("1783499700000"));
        assertTrue(timestampValidator.isValid("1783500300000"));
    }

    @Test
    void rejectsTimestampOutsideFiveMinutes() {
        assertFalse(timestampValidator.isValid("1783499699999"));
        assertFalse(timestampValidator.isValid("1783500300001"));
    }

    @Test
    void rejectsInvalidTimestampText() {
        assertFalse(timestampValidator.isValid("not-a-number"));
    }
}
