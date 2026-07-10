package com.hf.openapi.gateway.security;

import java.time.Clock;
import java.util.Objects;

/**
 * 按秒级时间窗口校验外部请求时间戳。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
public class TimestampValidator {

    private final Clock clock;
    private final long allowedSkewMillis;

    public TimestampValidator(Clock clock, long allowedSkewSeconds) {
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.allowedSkewMillis = allowedSkewSeconds * 1000L;
    }

    /**
     * 判断时间戳是否在允许的请求时间窗口内。
     *
     * @param timestamp 毫秒时间戳
     * @return 时间戳是否有效
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    public boolean isValid(String timestamp) {
        try {
            long requestTime = Long.parseLong(timestamp);
            long currentTime = clock.millis();
            return Math.abs(currentTime - requestTime) <= allowedSkewMillis;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
