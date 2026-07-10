package com.hf.openapi.gateway.support;

import java.io.Serializable;

/**
 * 网关统一响应包装。
 *
 * @author LeonardoEzio
 * @version v1.0.0 create at 2026-07-09 18:36
 */
public class GatewayResponse<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 业务响应码。
     */
    private int code;

    /**
     * 业务消息编码。
     */
    private String msgCode;

    /**
     * 响应标题。
     */
    private String title;

    /**
     * 响应消息。
     */
    private String msg;

    /**
     * 响应数据。
     */
    private T data;

    /**
     * 构建失败响应。
     *
     * @param code 业务响应码
     * @param msgCode 业务消息编码
     * @param msg 响应消息
     * @param data 响应数据
     * @param <T> 响应数据类型
     * @return 统一响应对象
     * @author LeonardoEzio
     * @since 2026-07-09 18:36
     */
    public static <T> GatewayResponse<T> of(int code, String msgCode, String msg, T data) {
        GatewayResponse<T> response = new GatewayResponse<>();
        response.setCode(code);
        response.setMsgCode(msgCode);
        response.setTitle(null);
        response.setMsg(msg);
        response.setData(data);
        return response;
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMsgCode() {
        return msgCode;
    }

    public void setMsgCode(String msgCode) {
        this.msgCode = msgCode;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
