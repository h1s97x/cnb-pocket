package dev.h1s97x.cnbpocket.core.oauth

import dev.h1s97x.cnbpocket.core.net.CnbException
import java.nio.charset.StandardCharsets
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.interfaces.RSAPublicKey
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OidcIdTokenValidatorTest {
    private val now = 1_700_000_000L
    private val issuer = "https://cnb.cool"
    private val clientId = "test-client"
    private val nonce = "test-nonce"
    private lateinit var keyPair: KeyPair
    private val validator = OidcIdTokenValidator { now }

    @Before
    fun setUp() {
        keyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
    }

    @Test
    fun validTokenReturnsIdentity() {
        val identity = validate()

        assertEquals("user-1", identity.subject)
        assertEquals(issuer, identity.issuer)
    }

    @Test
    fun rejectsTokenSignedByDifferentKey() {
        val otherKey = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val error = failure {
            validate(token = token(defaultClaims(), signingKey = otherKey.private))
        }

        assertTrue(error is CnbException.InvalidInput)
        assertTrue(error.message.orEmpty().contains("签名"))
    }

    @Test
    fun rejectsTamperedSignature() {
        val token = token(defaultClaims())
        val segments = token.split('.')
        val signature = Base64.getUrlDecoder().decode(segments[2]).also {
            it[0] = (it[0].toInt() xor 1).toByte()
        }
        val tampered = "${segments[0]}.${segments[1]}.${base64Url(signature)}"

        assertTrue(failure { validate(token = tampered) } is CnbException.InvalidInput)
    }

    @Test
    fun rejectsUnsupportedSignatureAlgorithmsBeforeVerification() {
        val header = """{"alg":"HS256","typ":"JWT"}"""
        val token = "${base64Url(header)}.${base64Url(defaultClaims())}.${base64Url(byteArrayOf(1))}"

        val error = failure { validate(token = token) }

        assertTrue(error.message.orEmpty().contains("算法"))
    }

    @Test
    fun rejectsIssuerMismatch() {
        val error = failure {
            validate(token = token(defaultClaims(issuer = "https://evil.example")))
        }

        assertTrue(error.message.orEmpty().contains("签发方"))
    }

    @Test
    fun rejectsAudienceMismatch() {
        val error = failure {
            validate(token = token(defaultClaims(audience = "\"other-client\"")))
        }

        assertTrue(error.message.orEmpty().contains("不属于当前应用"))
    }

    @Test
    fun multipleAudiencesRequireMatchingAuthorizedParty() {
        val audience = """["$clientId","other-client"]"""
        assertTrue(
            failure { validate(token = token(defaultClaims(audience = audience))) } is CnbException.InvalidInput,
        )

        val valid = validate(token = token(defaultClaims(audience = audience, authorizedParty = clientId)))
        assertEquals("user-1", valid.subject)
    }

    @Test
    fun authorizedPartyMismatchIsRejected() {
        val error = failure {
            validate(token = token(defaultClaims(authorizedParty = "other-client")))
        }

        assertTrue(error.message.orEmpty().contains("不属于当前应用"))
    }

    @Test
    fun rejectsExpiredTokenBeyondClockSkew() {
        val expired = failure {
            validate(token = token(defaultClaims(expiresAt = now - 61)))
        }
        assertTrue(expired.message.orEmpty().contains("过期"))

        val withinSkew = validate(token = token(defaultClaims(expiresAt = now - 60)))
        assertEquals("user-1", withinSkew.subject)
    }

    @Test
    fun rejectsMissingExpiry() {
        val claims = """{"iss":"$issuer","sub":"user-1","aud":"$clientId","nonce":"$nonce"}"""

        val error = failure { validate(token = token(claims)) }

        assertTrue(error.message.orEmpty().contains("有效期"))
    }

    @Test
    fun rejectsNonceMismatch() {
        val error = failure {
            validate(token = token(defaultClaims(nonce = "other-nonce")))
        }

        assertTrue(error.message.orEmpty().contains("校验失败"))
    }

    @Test
    fun rejectsMalformedTokenAndUnknownKeyId() {
        assertTrue(failure { validate(token = "not-a-jwt") } is CnbException.InvalidInput)

        val header = """{"alg":"RS256","kid":"unknown-key","typ":"JWT"}"""
        assertTrue(
            failure { validate(token = token(defaultClaims(), header = header)) } is CnbException.InvalidInput,
        )
    }

    private fun validate(
        token: String = token(defaultClaims()),
    ): OidcIdentity = validator.validate(
        idToken = token,
        jwks = OidcJwkSet(listOf(jwk("key-1"))),
        expectedIssuer = issuer,
        expectedClientId = clientId,
        expectedNonce = nonce,
    )

    private fun failure(block: () -> Unit): CnbException = runCatching(block).exceptionOrNull() as CnbException

    private fun defaultClaims(
        issuer: String = this.issuer,
        audience: String = "\"$clientId\"",
        authorizedParty: String? = null,
        expiresAt: Long = now + 3600,
        nonce: String = this.nonce,
    ): String {
        val azp = authorizedParty?.let { ",\"azp\":\"$it\"" }.orEmpty()
        return """{"iss":"$issuer","sub":"user-1","aud":$audience,"exp":$expiresAt,"nonce":"$nonce"$azp}"""
    }

    private fun token(
        claims: String,
        header: String = """{"alg":"RS256","kid":"key-1","typ":"JWT"}""",
        signingKey: java.security.PrivateKey = keyPair.private,
    ): String {
        val encodedHeader = base64Url(header)
        val encodedClaims = base64Url(claims)
        val input = "$encodedHeader.$encodedClaims"
        val signature = Signature.getInstance("SHA256withRSA").run {
            initSign(signingKey)
            update(input.toByteArray(StandardCharsets.US_ASCII))
            sign()
        }
        return "$input.${base64Url(signature)}"
    }

    private fun jwk(kid: String?): OidcJwk {
        val publicKey = keyPair.public as RSAPublicKey
        return OidcJwk(
            kty = "RSA",
            kid = kid,
            use = "sig",
            alg = "RS256",
            n = base64Url(publicKey.modulus.toByteArray()),
            e = base64Url(publicKey.publicExponent.toByteArray()),
        )
    }

    private fun base64Url(value: String): String =
        base64Url(value.toByteArray(StandardCharsets.UTF_8))

    private fun base64Url(value: ByteArray): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value)
}
