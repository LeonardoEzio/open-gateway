package com.hf.openapi.gateway.security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * 构建规范签名文本，并计算外部请求签名。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
public class SignatureService {

    private static final char[] HEX_CHARS = "0123456789ABCDEF".toCharArray();

    private final ObjectMapper objectMapper;

    public SignatureService() {
        this(new ObjectMapper());
    }

    public SignatureService(ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
    }

    /**
     * 将请求参数转换为按字典序排序的稳定 JSON。
     *
     * @param params 请求参数
     * @return 规范 JSON
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    public String toCanonicalJson(Map<String, Object> params) {
        try {
            return objectMapper.writeValueAsString(canonicalizeValue(params));
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Failed to build canonical signature JSON", e);
        }
    }

    @SuppressWarnings("unchecked")
    private Object canonicalizeValue(Object value) {
        if (value instanceof Map) {
            Map<String, Object> sortedMap = new TreeMap<>();
            Map<?, ?> sourceMap = (Map<?, ?>) value;
            for (Map.Entry<?, ?> entry : sourceMap.entrySet()) {
                sortedMap.put(String.valueOf(entry.getKey()), canonicalizeValue(entry.getValue()));
            }
            return sortedMap;
        }
        if (value instanceof List) {
            List<Object> sortedItems = new ArrayList<>();
            for (Object item : (List<Object>) value) {
                sortedItems.add(canonicalizeValue(item));
            }
            return sortedItems;
        }
        return value;
    }

    /**
     * 使用指定签名算法对规范 JSON 进行签名。
     *
     * @param algorithm 签名算法
     * @param clientSecret 第三方应用密钥
     * @param canonicalJson 规范 JSON
     * @return 大写签名文本
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    public String sign(SignatureAlgorithm algorithm, String clientSecret, String canonicalJson) {
        Objects.requireNonNull(algorithm, "algorithm must not be null");
        Objects.requireNonNull(clientSecret, "clientSecret must not be null");
        Objects.requireNonNull(canonicalJson, "canonicalJson must not be null");
        String plainText = clientSecret + canonicalJson + clientSecret;
        if (SignatureAlgorithm.HMAC_SHA256.equals(algorithm)) {
            return hmacSha256(clientSecret, plainText);
        }
        if (SignatureAlgorithm.MD5.equals(algorithm)) {
            return digest("MD5", plainText);
        }
        return digest("SHA-256", plainText);
    }

    /**
     * 通过重新计算签名校验外部传入签名。
     *
     * @param algorithm 签名算法
     * @param clientSecret 第三方应用密钥
     * @param canonicalJson 规范 JSON
     * @param providedSign 外部传入签名
     * @return 签名统一转大写后是否一致
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    public boolean verify(SignatureAlgorithm algorithm, String clientSecret, String canonicalJson, String providedSign) {
        if (providedSign == null) {
            return false;
        }
        return sign(algorithm, clientSecret, canonicalJson).equals(providedSign.toUpperCase());
    }

    private String digest(String algorithm, String plainText) {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance(algorithm);
            return toHex(messageDigest.digest(plainText.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Unsupported digest algorithm: " + algorithm, e);
        }
    }

    private String hmacSha256(String clientSecret, String plainText) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(clientSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return toHex(mac.doFinal(plainText.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to calculate HMAC-SHA256 signature", e);
        }
    }

    private String toHex(byte[] bytes) {
        char[] chars = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int value = bytes[i] & 0xFF;
            chars[i * 2] = HEX_CHARS[value >>> 4];
            chars[i * 2 + 1] = HEX_CHARS[value & 0x0F];
        }
        return new String(chars);
    }
}
