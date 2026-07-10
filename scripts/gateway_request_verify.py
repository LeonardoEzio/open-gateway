#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
对外网关真实请求验证脚本。

直接运行：
python gateway_request_verify.py

脚本会自行组装请求参数、计算签名、URL 编码并发起请求。
"""

import hashlib
import hmac
import json
import time
import urllib.error
import urllib.parse
import urllib.request


# =========================
# 请求配置：按需直接修改这里
# =========================

GATEWAY_URL = "http://127.0.0.1:18080/open"

CLIENT_ID = "demo-client"
CLIENT_SECRET = "demo-secret"
METHOD = "demo.echo"
ALGORITHM = "MD5"
NONCE = "python-nonce-001"

# 可选值：GET / POST
HTTP_METHOD = "POST"

# GET 请求业务参数
GET_PARAMS = {
    "deviceId": "D1001",
}

# POST JSON 请求业务参数
POST_JSON_BODY = {
    "deviceId": "D1001",
    "temperature": 26,
}


def canonical_json(params):
    """将参数按字典序排序后转为紧凑 JSON。"""
    return json.dumps(dict(sorted(params.items())), ensure_ascii=False, separators=(",", ":"))


def build_sign(algorithm, client_secret, params):
    """按网关当前规则生成大写签名。"""
    plain_json = canonical_json(params)
    plain_text = client_secret + plain_json + client_secret
    algorithm = algorithm.upper()
    if algorithm == "MD5":
        digest = hashlib.md5(plain_text.encode("utf-8")).hexdigest()
    elif algorithm == "SHA256":
        digest = hashlib.sha256(plain_text.encode("utf-8")).hexdigest()
    elif algorithm == "HMAC_SHA256":
        digest = hmac.new(
            client_secret.encode("utf-8"),
            plain_text.encode("utf-8"),
            hashlib.sha256,
        ).hexdigest()
    else:
        raise ValueError("不支持的签名算法: {}".format(algorithm))
    return digest.upper(), plain_json


def build_sign_params(timestamp, business_params):
    """组装参与签名的参数。"""
    sign_params = dict(business_params)
    sign_params["method"] = METHOD
    sign_params["timestamp"] = timestamp
    if NONCE:
        sign_params["nonce"] = NONCE
    return sign_params


def build_public_query(timestamp, sign):
    """组装网关公共 query 参数。"""
    query = {
        "clientId": CLIENT_ID,
        "method": METHOD,
        "timestamp": timestamp,
        "sign": sign,
    }
    if NONCE:
        query["nonce"] = NONCE
    return query


def normalize_query_params(params):
    """GET/query 参数到达网关后都是字符串，这里签名前也转成字符串保持一致。"""
    normalized = {}
    for key, value in params.items():
        if isinstance(value, (list, tuple)):
            normalized[key] = [str(item) for item in value]
        else:
            normalized[key] = str(value)
    return normalized


def send_get(timestamp):
    """发起 GET 请求。"""
    get_params = normalize_query_params(GET_PARAMS)
    sign, plain_json = build_sign(ALGORITHM, CLIENT_SECRET, build_sign_params(timestamp, get_params))
    query = build_public_query(timestamp, sign)
    query.update(get_params)
    url = GATEWAY_URL + "?" + urllib.parse.urlencode(query, doseq=True)
    return execute_request("GET", url, None, None, plain_json, sign)


def send_post(timestamp):
    """发起 POST JSON 请求。"""
    sign, plain_json = build_sign(ALGORITHM, CLIENT_SECRET, build_sign_params(timestamp, POST_JSON_BODY))
    query = build_public_query(timestamp, sign)
    url = GATEWAY_URL + "?" + urllib.parse.urlencode(query)
    body_text = json.dumps(POST_JSON_BODY, ensure_ascii=False, separators=(",", ":"))
    body = body_text.encode("utf-8")
    headers = {"Content-Type": "application/json"}
    return execute_request("POST", url, body, headers, plain_json, sign)


def execute_request(method, url, body, headers, plain_json, sign):
    """执行 HTTP 请求并打印请求、签名、响应信息。"""
    print("签名原文 JSON: {}".format(plain_json))
    print("签名: {}".format(sign))
    print("请求方法: {}".format(method))
    print("请求地址: {}".format(url))
    if body:
        print("请求体: {}".format(body.decode("utf-8")))

    request = urllib.request.Request(url=url, data=body, headers=headers or {}, method=method)
    try:
        with urllib.request.urlopen(request, timeout=10) as response:
            response_body = response.read().decode("utf-8")
            print("响应状态: {}".format(response.status))
            print("响应内容: {}".format(response_body))
            return response.status, response_body
    except urllib.error.HTTPError as error:
        response_body = error.read().decode("utf-8")
        print("响应状态: {}".format(error.code))
        print("响应内容: {}".format(response_body))
        return error.code, response_body


def main():
    """脚本入口。"""
    timestamp = str(int(time.time() * 1000))
    if HTTP_METHOD.upper() == "GET":
        send_get(timestamp)
    elif HTTP_METHOD.upper() == "POST":
        send_post(timestamp)
    else:
        raise ValueError("不支持的请求方式: {}".format(HTTP_METHOD))


if __name__ == "__main__":
    main()
