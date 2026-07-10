package com.hf.openapi.gateway.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 提取支持的请求体参数，用于签名计算。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
public class RequestParamExtractor {

    private final ObjectMapper objectMapper;

    public RequestParamExtractor() {
        this(new ObjectMapper());
    }

    public RequestParamExtractor(ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
    }

    /**
     * 从支持的内容类型中提取请求体参数。
     *
     * @param contentType 请求内容类型
     * @param body 请求体字节
     * @return 请求体参数
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    public Map<String, Object> extractBodyParams(MediaType contentType, byte[] body) {
        if (body == null || body.length == 0) {
            return new LinkedHashMap<>();
        }
        if (contentType != null && MediaType.APPLICATION_FORM_URLENCODED.isCompatibleWith(contentType)) {
            return extractFormParams(body);
        }
        if (contentType != null && MediaType.APPLICATION_JSON.isCompatibleWith(contentType)) {
            return extractJsonParams(body);
        }
        return new LinkedHashMap<>();
    }

    private Map<String, Object> extractJsonParams(byte[] body) {
        try {
            JsonNode rootNode = objectMapper.readTree(body);
            if (!rootNode.isObject()) {
                throw new IllegalArgumentException("Only JSON object body is supported by external gateway signature");
            }
            return objectMapper.convertValue(rootNode, new TypeReference<Map<String, Object>>() {
            });
        } catch (IOException e) {
            throw new IllegalArgumentException("Invalid JSON request body", e);
        }
    }

    private Map<String, Object> extractFormParams(byte[] body) {
        String formText = new String(body, StandardCharsets.UTF_8);
        URI formUri = URI.create("http://localhost/?" + formText);
        MultiValueMap<String, String> queryParams = UriComponentsBuilder.fromUri(formUri).build(true).getQueryParams();
        Map<String, Object> params = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> entry : queryParams.entrySet()) {
            List<String> values = entry.getValue();
            params.put(entry.getKey(), values.size() == 1 ? values.get(0) : values);
        }
        return params;
    }

    /**
     * 将 query 参数转换为签名参数，并排除网关公共参数。
     *
     * @param queryParams 请求 query 参数
     * @return 业务 query 参数
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    public Map<String, Object> extractBusinessQueryParams(MultiValueMap<String, String> queryParams) {
        Map<String, Object> result = new LinkedHashMap<>();
        MultiValueMap<String, String> source = queryParams == null ? new LinkedMultiValueMap<>() : queryParams;
        for (Map.Entry<String, List<String>> entry : source.entrySet()) {
            if (PublicQueryParam.isPublicParam(entry.getKey())) {
                continue;
            }
            List<String> values = entry.getValue();
            result.put(entry.getKey(), values.size() == 1 ? values.get(0) : values);
        }
        return result;
    }
}
