package dev.h1s97x.cnbpocket.core.oauth

import dev.h1s97x.cnbpocket.core.net.CnbException
import java.math.BigInteger
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.PublicKey
import java.security.Signature
import java.security.spec.RSAPublicKeySpec
import java.util.Base64
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Serializable
internal data class OidcDiscovery(
    val issuer: String,
    @SerialName("authorization_endpoint") val authorizationEndpoint: String,
    @SerialName("token_endpoint") val tokenEndpoint: String,
    @SerialName("jwks_uri") val jwksUri: String,
    @SerialName("revocation_endpoint") val revocationEndpoint: String? = null,
    @SerialName("scopes_supported") val scopesSupported: List<String> = emptyList(),
    @SerialName("code_challenge_methods_supported") val codeChallengeMethodsSupported: List<String> = emptyList(),
    @SerialName("id_token_signing_alg_values_supported") val idTokenSigningAlgValuesSupported: List<String> = emptyList(),
)

@Serializable
internal data class OidcJwkSet(
    val keys: List<OidcJwk> = emptyList(),
)

@Serializable
internal data class OidcJwk(
    val kty: String? = null,
    val kid: String? = null,
    val use: String? = null,
    val alg: String? = null,
    val n: String? = null,
    val e: String? = null,
)

internal data class OidcIdentity(
    val subject: String,
    val issuer: String,
)

/** 校验 OIDC id_token：仅接受 RS256，验签后再核对签发方、受众、有效期与 nonce。 */
internal class OidcIdTokenValidator(
    private val nowSeconds: () -> Long = { System.currentTimeMillis() / 1000 },
) {
    fun validate(
        idToken: String,
        jwks: OidcJwkSet,
        expectedIssuer: String,
        expectedClientId: String,
        expectedNonce: String,
    ): OidcIdentity {
        val segments = idToken.split('.')
        if (segments.size != 3 || segments.any { it.isBlank() }) fail("身份令牌格式无效")
        val header = decodeJsonObject(segments[0]) ?: fail("身份令牌格式无效")
        if (header.string("alg") != SIGNING_ALGORITHM) {
            fail("身份令牌签名算法不受支持")
        }
        val signature = decodeBase64Url(segments[2]) ?: fail("身份令牌格式无效")
        val signedInput = "${segments[0]}.${segments[1]}".toByteArray(StandardCharsets.US_ASCII)
        if (!verifySignature(signedInput, signature, header, jwks)) {
            fail("身份令牌签名校验失败")
        }
        val claims = decodeJsonObject(segments[1]) ?: fail("身份令牌格式无效")
        val issuer = claims.string("iss")
        if (issuer != expectedIssuer) fail("身份令牌签发方与当前 CNB 实例不一致")
        val subject = claims.string("sub")?.takeIf { it.isNotBlank() } ?: fail("身份令牌缺少用户标识")
        val audiences = claims.audiences()
        if (expectedClientId !in audiences) fail("身份令牌不属于当前应用")
        val authorizedParty = claims.string("azp")
        if (authorizedParty != null && authorizedParty != expectedClientId) {
            fail("身份令牌不属于当前应用")
        }
        if (audiences.size > 1 && authorizedParty != expectedClientId) {
            fail("身份令牌不属于当前应用")
        }
        val expiresAt = claims.longClaim("exp") ?: fail("身份令牌缺少有效期")
        if (nowSeconds() > expiresAt + CLOCK_SKEW_SECONDS) fail("登录身份令牌已过期，请重新授权。")
        val nonce = claims.string("nonce")
        if (nonce == null || expectedNonce.isBlank() ||
            !MessageDigest.isEqual(
                nonce.toByteArray(StandardCharsets.UTF_8),
                expectedNonce.toByteArray(StandardCharsets.UTF_8),
            )
        ) {
            fail("身份令牌校验失败，请重新授权。")
        }
        return OidcIdentity(subject = subject, issuer = issuer)
    }

    private fun verifySignature(
        signedInput: ByteArray,
        signature: ByteArray,
        header: JsonObject,
        jwks: OidcJwkSet,
    ): Boolean {
        val kid = header.string("kid")
        val candidates = jwks.keys.filter { key ->
            key.kty == "RSA" &&
                (key.use == null || key.use == "sig") &&
                (key.alg == null || key.alg == SIGNING_ALGORITHM) &&
                (kid == null || key.kid == kid)
        }
        return candidates.any { key ->
            val publicKey = key.toPublicKey() ?: return@any false
            runCatching {
                Signature.getInstance(SIGNATURE_INSTANCE).run {
                    initVerify(publicKey)
                    update(signedInput)
                    verify(signature)
                }
            }.getOrDefault(false)
        }
    }

    private fun OidcJwk.toPublicKey(): PublicKey? {
        val modulusValue = n?.takeIf { it.isNotBlank() } ?: return null
        val exponentValue = e?.takeIf { it.isNotBlank() } ?: return null
        val modulusBytes = decodeBase64Url(modulusValue) ?: return null
        val exponentBytes = decodeBase64Url(exponentValue) ?: return null
        val modulus = BigInteger(1, modulusBytes)
        val exponent = BigInteger(1, exponentBytes)
        if (modulus.bitLength() < MIN_RSA_BITS || exponent < MIN_RSA_EXPONENT) return null
        return runCatching {
            KeyFactory.getInstance("RSA").generatePublic(RSAPublicKeySpec(modulus, exponent))
        }.getOrNull()
    }

    private fun JsonObject.audiences(): List<String> = when (val value = this["aud"]) {
        is JsonPrimitive -> listOfNotNull(value.stringOrNull()?.takeIf { it.isNotBlank() })
        is JsonArray -> value.mapNotNull { (it as? JsonPrimitive)?.stringOrNull()?.takeIf(String::isNotBlank) }
        else -> emptyList()
    }

    private fun JsonObject.string(name: String): String? =
        (this[name] as? JsonPrimitive)?.stringOrNull()

    private fun JsonObject.longClaim(name: String): Long? {
        val primitive = this[name] as? JsonPrimitive ?: return null
        if (primitive.isString) return null
        return primitive.content.toLongOrNull()
    }

    private fun JsonPrimitive.stringOrNull(): String? = if (isString) content else null

    private fun decodeJsonObject(segment: String): JsonObject? {
        val text = decodeBase64Url(segment)?.toString(StandardCharsets.UTF_8) ?: return null
        return runCatching { Json.parseToJsonElement(text) as? JsonObject }.getOrNull()
    }

    private fun decodeBase64Url(value: String): ByteArray? =
        runCatching { Base64.getUrlDecoder().decode(value) }.getOrNull()

    private fun fail(reason: String): Nothing =
        throw CnbException.InvalidInput(if (reason.endsWith("。")) reason else "$reason，请重新授权。")

    private companion object {
        const val SIGNING_ALGORITHM = "RS256"
        const val SIGNATURE_INSTANCE = "SHA256withRSA"
        const val CLOCK_SKEW_SECONDS = 60L
        const val MIN_RSA_BITS = 2048
        val MIN_RSA_EXPONENT: BigInteger = BigInteger.valueOf(3)
    }
}
