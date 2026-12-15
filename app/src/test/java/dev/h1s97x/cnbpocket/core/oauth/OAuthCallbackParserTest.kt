package dev.h1s97x.cnbpocket.core.oauth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OAuthCallbackParserTest {
    @Test
    fun validCallbackIsParsed() {
        val callback = OAuthCallbackParser.parse(
            "cnbpocket://oauth/callback?code=abc%2B123&state=state-1",
            "state-1",
        )
        assertEquals("abc+123", callback.getOrThrow().code)
    }

    @Test
    fun mismatchedStateIsRejectedWithoutConsumingPendingAuthorization() {
        val failure = OAuthCallbackParser.parse(
            "cnbpocket://oauth/callback?code=abc&state=attacker",
            "state-1",
        ).exceptionOrNull()
        assertTrue(failure is OAuthCallbackException)
        assertFalse((failure as OAuthCallbackException).consumePending)
    }

    @Test
    fun foreignSchemeAndHostAreRejected() {
        assertTrue(OAuthCallbackParser.parse(
            "https://oauth/callback?code=abc&state=state-1",
            "state-1",
        ).isFailure)
        assertTrue(OAuthCallbackParser.parse(
            "cnbpocket://other/callback?code=abc&state=state-1",
            "state-1",
        ).isFailure)
    }

    @Test
    fun authorizationErrorIsSurfaced() {
        val result = OAuthCallbackParser.parse(
            "cnbpocket://oauth/callback?error=server_error&error_description=User+cancelled&state=state-1",
            "state-1",
        )
        assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("User cancelled"))
        assertTrue((result.exceptionOrNull() as OAuthCallbackException).consumePending)
    }

    @Test
    fun deniedAuthorizationHasClearCancellationMessageAndConsumesPending() {
        val failure = OAuthCallbackParser.parse(
            "cnbpocket://oauth/callback?error=access_denied&state=state-1",
            "state-1",
        ).exceptionOrNull() as OAuthCallbackException
        assertTrue(failure.message.orEmpty().contains("取消"))
        assertTrue(failure.consumePending)
    }

    @Test
    fun missingCodeIsRejected() {
        assertTrue(OAuthCallbackParser.parse(
            "cnbpocket://oauth/callback?state=state-1",
            "state-1",
        ).isFailure)
    }
}
