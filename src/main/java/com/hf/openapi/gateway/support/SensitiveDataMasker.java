package com.hf.openapi.gateway.support;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 网关写日志前对敏感字段值进行脱敏。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
public class SensitiveDataMasker {

    private static final String MASK_VALUE = "******";

    private final List<Pattern> jsonFieldPatterns = new ArrayList<>();

    public SensitiveDataMasker(Collection<String> sensitiveFields) {
        if (sensitiveFields != null) {
            for (String field : sensitiveFields) {
                jsonFieldPatterns.add(Pattern.compile("(\"" + Pattern.quote(field) + "\"\\s*:\\s*\")([^\"]*)(\")",
                        Pattern.CASE_INSENSITIVE));
            }
        }
    }

    /**
     * 在类 JSON 文本中脱敏已配置的敏感字段。
     *
     * @param rawText 原始日志文本
     * @return 脱敏后的日志文本
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    public String mask(String rawText) {
        if (rawText == null || rawText.isEmpty()) {
            return rawText;
        }
        String masked = rawText;
        for (Pattern pattern : jsonFieldPatterns) {
            masked = pattern.matcher(masked).replaceAll("$1" + MASK_VALUE + "$3");
        }
        return masked;
    }
}
