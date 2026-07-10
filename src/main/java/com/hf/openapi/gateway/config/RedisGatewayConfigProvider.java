package com.hf.openapi.gateway.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hf.openapi.gateway.exception.GatewayAccessException;
import com.hf.openapi.gateway.exception.GatewayErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Optional;

/**
 * 从 Redis 缓存读取第三方应用和开放方法路由配置。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
@Component
@ConditionalOnProperty(prefix = "openapi.gateway.config", name = "source", havingValue = "redis")
public class RedisGatewayConfigProvider implements GatewayConfigProvider {

    private static final Logger LOGGER = LoggerFactory.getLogger(RedisGatewayConfigProvider.class);
    private static final String CLIENT_KEY_PREFIX = "openapi:gateway:client:";
    private static final String CLIENT_ROUTES_KEY_PREFIX = "openapi:gateway:client-routes:";
    private static final String UNKNOWN_REDIS_KEY = "unknown";

    private final ReactiveStringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisGatewayConfigProvider(ReactiveStringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<ExternalClientConfig> findClient(String clientId) {
        String key = clientKey(clientId);
        return redisTemplate.opsForValue()
                .get(key)
                // 第三方应用基础信息按单 key 存储，value 为客户端配置 JSON。
                .map(json -> readClientConfig(key, json));
    }

    @Override
    public Mono<MethodRouteConfig> findRoute(String clientId, String method) {
        String key = clientRoutesKey(clientId);
        return redisTemplate.opsForHash()
                // 某个客户端可调用的开放方法按 Redis Hash 聚合，field 为 method 编码。
                .get(key, method)
                .cast(String.class)
                .map(json -> readRouteConfig(key, method, json));
    }

    /**
     * 构建第三方应用配置的 Redis key。
     *
     * @param clientId 第三方应用标识
     * @return Redis key
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    public static String clientKey(String clientId) {
        return CLIENT_KEY_PREFIX + clientId;
    }

    /**
     * 构建第三方应用授权路由集合的 Redis key。
     *
     * @param clientId 第三方应用标识
     * @return Redis key
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    public static String clientRoutesKey(String clientId) {
        return CLIENT_ROUTES_KEY_PREFIX + clientId;
    }

    /**
     * 安全读取 JSON 格式的第三方应用配置。
     *
     * @param json Redis 中的 JSON 值
     * @return 第三方应用配置
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    public Optional<ExternalClientConfig> tryReadClientConfig(String json) {
        if (json == null || json.trim().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(readClientConfig(json));
    }

    /**
     * 读取 JSON 格式的第三方应用配置。
     *
     * @param json Redis 中的 JSON 值
     * @return 第三方应用配置
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    public ExternalClientConfig readClientConfig(String json) {
        return readClientConfig(UNKNOWN_REDIS_KEY, json);
    }

    private ExternalClientConfig readClientConfig(String key, String json) {
        try {
            // 后台可能用 StringRedisTemplate 直接写 JSON，也可能用 JSON 序列化器写出双重编码字符串。
            return objectMapper.readValue(normalizeRedisJson(json), ExternalClientConfig.class);
        } catch (JsonProcessingException e) {
            LOGGER.warn("Redis gateway client config parse failed, key={}", key, e);
            throw new GatewayAccessException(GatewayErrorCode.CONFIG_INVALID, "Invalid Redis client config JSON",
                    HttpStatus.BAD_REQUEST);
        }
    }

    /**
     * 读取 JSON 格式的方法路由配置。
     *
     * @param json Redis 中的 JSON 值
     * @return 方法路由配置
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    public MethodRouteConfig readRouteConfig(String json) {
        return readRouteConfig(UNKNOWN_REDIS_KEY, UNKNOWN_REDIS_KEY, json);
    }

    private MethodRouteConfig readRouteConfig(String key, String field, String json) {
        try {
            // 路由配置同样兼容普通 JSON 和外层带引号的 JSON 字符串。
            return objectMapper.readValue(normalizeRedisJson(json), MethodRouteConfig.class);
        } catch (JsonProcessingException e) {
            LOGGER.warn("Redis gateway route config parse failed, key={}, field={}", key, field, e);
            throw new GatewayAccessException(GatewayErrorCode.CONFIG_INVALID, "Invalid Redis route config JSON",
                    HttpStatus.BAD_REQUEST);
        }
    }

    /**
     * 兼容后台使用 JSON 序列化器写入 Redis 时产生的二次编码字符串。
     *
     * @param json Redis 原始字符串
     * @return 可直接反序列化为配置对象的 JSON 对象字符串
     * @throws JsonProcessingException JSON 字符串格式非法时抛出
     * @author LeonardoEzio
     * @since 2026-07-10 14:34
     */
    private String normalizeRedisJson(String json) throws JsonProcessingException {
        String text = json == null ? "" : json.trim();
        if (text.startsWith("\"") && text.endsWith("\"")) {
            // 例如 Redis 中为 "{\"clientSecret\":\"xxx\"}" 时，先还原成 {"clientSecret":"xxx"}。
            return objectMapper.readValue(text, String.class);
        }
        return text;
    }
}
