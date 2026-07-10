package com.hf.openapi.gateway.support;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 网关公共 query 参数名称。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-08 17:50
 */
public final class PublicQueryParam {

    public static final String CLIENT_ID = "clientId";
    public static final String METHOD = "method";
    public static final String TIMESTAMP = "timestamp";
    public static final String SIGN = "sign";
    public static final String NONCE = "nonce";

    private static final Set<String> PUBLIC_PARAMS = new HashSet<>(Arrays.asList(
            CLIENT_ID, METHOD, TIMESTAMP, SIGN, NONCE
    ));

    private PublicQueryParam() {
    }

    /**
     * 判断 query 参数是否为网关保留公共参数。
     *
     * @param name query 参数名称
     * @return 是否为公共参数
     * @author LeonardoEzio
     * @since 2026-07-08 17:50
     */
    public static boolean isPublicParam(String name) {
        return PUBLIC_PARAMS.contains(name);
    }
}
