package dev.h1s97x.cnbpocket.core.json

import kotlinx.serialization.json.Json

/** 容忍未知字段与类型漂移：CNB 响应字段多于 DTO 且枚举会扩展，解析异常不得穿透到 UI。 */
val CnbJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    isLenient = true
    explicitNulls = false
}
