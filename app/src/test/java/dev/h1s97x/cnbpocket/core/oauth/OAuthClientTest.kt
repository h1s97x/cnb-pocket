package dev.h1s97x.cnbpocket.core.oauth

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OAuthClientTest {
    private val client = OAuthClient()

    @Test
    fun authorizationUrlContainsRequiredParameters() {
        val url = client.authorizationUrl("https://cnb.cool", "client-id", "random-state").toHttpUrl()
        assertEquals("cnb.cool", url.host)
        assertEquals("/oauth2/auth", url.encodedPath)
        assertEquals("client-id", url.queryParameter("client_id"))
        assertEquals(OAUTH_REDIRECT_URI, url.queryParameter("redirect_uri"))
        assertEquals("code", url.queryParameter("response_type"))
        assertEquals("random-state", url.queryParameter("state"))
        assertNull(url.queryParameter("client_secret"))
    }

    @Test
    fun generatedStatesAreRandom() {
        assertNotEquals(client.newState(), client.newState())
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
