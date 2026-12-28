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

/** CNB 的错误体是 `{errcode, errmsg}`，与 GitHub 的 `{message}` 不同。 */
@Serializable
data class ApiErrorBody(
    @SerialName("errcode") val errcode: Int? = null,
    @SerialName("errmsg") val errmsg: String? = null,
)

/** CNB 的 NullTime 在仓库列表里是字符串，在详情里是对象，两种都兼容。 */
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
