package dev.h1s97x.cnbpocket.core.store

import dev.h1s97x.cnbpocket.core.json.CnbJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoredTokensTest {
    @Test
    fun usernameSurvivesSessionPayloadRoundTrip() {
        val stored = StoredTokens("test-only-token", username = "alice")
        val decoded = CnbJson.decodeFromString<StoredTokens>(CnbJson.encodeToString(stored))
        assertEquals("alice", decoded.username)
        assertEquals(stored, decoded)
    }

    @Test
    fun oldSessionPayloadDoesNotInventAUsername() {
        val stored = CnbJson.decodeFromString<StoredTokens>("""{"accessToken":"test-only-token"}""")
        assertNull(stored.username)
        assertTrue(stored.isUsable)
    }

    @Test
    fun manualTokenWithoutExpiryRemainsUsable() {
        assertTrue(StoredTokens("token").isUsable)
    }

    @Test
    fun expiredTokenWithoutRefreshIsNotUsable() {
        assertFalse(StoredTokens("token", expiresAt = 1).isUsable)
    }

    @Test
    fun expiredOAuthTokenWithRefreshRemainsUsable() {
        assertTrue(StoredTokens("token", refreshToken = "refresh", expiresAt = 1).isUsable)
    }

    @Test
    fun oauthRequiresRefreshTokenClientAndEndpoint() {
        assertFalse(StoredTokens("token", refreshToken = "refresh").isOAuth)
        assertTrue(
            StoredTokens(
                "token",
                refreshToken = "refresh",
                clientId = "client",
                oauthBaseUrl = "https://cnb.cool",
            ).isOAuth,
        )
    }
}
