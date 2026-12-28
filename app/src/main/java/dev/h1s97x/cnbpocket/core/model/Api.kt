package dev.h1s97x.cnbpocket.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

/** CNB 错误体为 `errcode`/`errmsg`，非 GitHub 的 `message`。 */
@Serializable
data class ApiErrorBody(
    @SerialName("errcode") val errcode: Int? = null,
    @SerialName("errmsg") val errmsg: String? = null,
)

/** 兼容 NullTime 的两种形态：列表返回字符串，详情返回对象。 */
@Serializable(with = NullTimeSerializer::class)
data class NullTime(
    @SerialName("time") val time: String? = null,
    @SerialName("valid") val valid: Boolean = false,
) {
    fun displayText(): String =
        if (valid && !time.isNullOrBlank()) time.take(10) else "—"
}

object NullTimeSerializer : KSerializer<NullTime> {
    override val descriptor = buildClassSerialDescriptor("NullTime")

    override fun deserialize(decoder: Decoder): NullTime {
        val element = (decoder as JsonDecoder).decodeJsonElement()
        val time = when (element) {
            is JsonObject -> (element["time"] as? JsonPrimitive)?.contentOrNull
            is JsonPrimitive -> element.contentOrNull
            else -> null
        }
        val valid = when (element) {
            is JsonObject -> (element["valid"] as? JsonPrimitive)?.booleanOrNull ?: !time.isNullOrBlank()
            is JsonPrimitive -> !element.contentOrNull.isNullOrBlank()
            else -> false
        }
        return NullTime(time = time, valid = valid)
    }

    override fun serialize(encoder: Encoder, value: NullTime) {
        (encoder as JsonEncoder).encodeJsonElement(
            buildJsonObject {
                put("time", value.time?.let(::JsonPrimitive) ?: JsonNull)
                put("valid", value.valid)
            },
        )
    }
}
