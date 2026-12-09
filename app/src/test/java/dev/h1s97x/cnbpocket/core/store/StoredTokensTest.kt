package dev.h1s97x.cnbpocket.core.store

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoredTokensTest {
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
