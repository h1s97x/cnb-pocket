package dev.h1s97x.cnbpocket.core.json

import kotlinx.serialization.json.Json

/**
 * CNB 接口返回的字段比 DTO 多得多，且枚举值会增长，
 * 因此这里必须容忍未知字段与类型漂移，不能让解析异常打穿到 UI。
 */
val CnbJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    isLenient = true
    explicitNulls = false
}
