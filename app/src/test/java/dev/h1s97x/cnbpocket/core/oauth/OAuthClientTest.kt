package dev.h1s97x.cnbpocket.core.oauth

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OAuthClientTest {
    private val client = OAuthClient()

    @Test
    fun authorizationUrlContainsRequiredParameters() {
        val url = client.authorizationUrl(
            webBase = "https://cnb.cool",
            clientId = "client-id",
            state = "random-state",
            redirectUri = OAUTH_REDIRECT_URI,
            codeChallenge = "challenge-value",
            nonce = "random-nonce",
        ).toHttpUrl()
        assertEquals("cnb.cool", url.host)
        assertEquals("/oauth2/auth", url.encodedPath)
        assertEquals("client-id", url.queryParameter("client_id"))
        assertEquals(OAUTH_REDIRECT_URI, url.queryParameter("redirect_uri"))
        assertEquals("code", url.queryParameter("response_type"))
        assertEquals("random-state", url.queryParameter("state"))
        assertEquals(OAUTH_SCOPES, url.queryParameter("scope"))
        assertEquals("random-nonce", url.queryParameter("nonce"))
        assertEquals("challenge-value", url.queryParameter("code_challenge"))
        assertEquals("S256", url.queryParameter("code_challenge_method"))
        assertNull(url.queryParameter("client_secret"))
    }

    @Test
    fun generatedStatesAreRandom() {
        assertNotEquals(client.newState(), client.newState())
    }

    @Test
    fun generatedNonceAndVerifierAreRandomAndVerifierIsValidPkceLength() {
        assertNotEquals(client.newNonce(), client.newNonce())
        val verifier = client.newCodeVerifier()
        assertNotEquals(verifier, client.newCodeVerifier())
        assertTrue(verifier.length in 43..128)
        assertTrue(verifier.all { it.isLetterOrDigit() || it in "-._~" })
    }

    @Test
    fun codeChallengeMatchesRfc7636S256Example() {
        val verifier = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", client.codeChallenge(verifier))
    }

    @Test
    fun tokenResponseKeepsPreviousRefreshTokenWhenServerOmitsIt() {
        val tokens = OAuthTokenResponse(
            accessToken = "new-access",
            expiresIn = 28_800,
        ).toStoredTokens(previousRefreshToken = "existing-refresh", clientId = "client")
        assertEquals("new-access", tokens.accessToken)
        assertEquals("existing-refresh", tokens.refreshToken)
        assertEquals("client", tokens.clientId)
    }
}
