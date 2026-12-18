package dev.h1s97x.cnbpocket.ui.explore

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PublicWebPolicyTest {
    @Test
    fun officialHttpsOriginsAreTrusted() {
        assertTrue(isPublicWebUrl("https://cnb.cool"))
        assertTrue(isPublicWebUrl("https://cnb.cool/org/repo/-/tree/main?path=README.md#readme"))
        assertTrue(isPublicWebUrl("https://docs.cnb.cool/zh/"))
        assertTrue(isPublicWebUrl("HTTPS://CNB.COOL:443/org/repo"))
        assertTrue(isPublicWebUrl("https://docs.cnb.cool:443/a%20b"))
        assertEquals(PublicWebNavigation.IN_APP, publicWebNavigation("https://cnb.cool/org/repo"))
        assertEquals(PublicWebNavigation.IN_APP, publicWebNavigation("https://docs.cnb.cool/"))
    }

    @Test
    fun unsupportedSchemesNeverNavigateOrLaunchExternally() {
        listOf("http://cnb.cool", "file:///etc/passwd", "content://cnb.cool/path",
            "javascript:alert(1)", "data:text/html,test", "intent://cnb.cool/#Intent;end",
            "mailto:test@example.com", "//cnb.cool/path").forEach {
            assertFalse(it, isPublicWebUrl(it))
            assertEquals(it, PublicWebNavigation.BLOCKED, publicWebNavigation(it))
        }
    }

    @Test
    fun lookalikeAndSubdomainOriginsAreNotTrusted() {
        listOf("https://cnb.cool.evil.example/", "https://evilcnb.cool/",
            "https://www.cnb.cool/", "https://other.docs.cnb.cool/", "https://cnb.cool./",
            "https://cnb-cool.example/", "https://cnb%2ecool/", "https://сnb.cool/").forEach {
            assertFalse(it, isPublicWebUrl(it))
        }
        assertEquals(PublicWebNavigation.EXTERNAL, publicWebNavigation("https://cnb.cool.evil.example/"))
        assertEquals(PublicWebNavigation.EXTERNAL, publicWebNavigation("https://example.com:443/help"))
    }

    @Test
    fun userInfoAndNonDefaultPortsAreBlockedEvenForExternalUrls() {
        listOf("https://user@cnb.cool/", "https://user:password@docs.cnb.cool/",
            "https://cnb.cool@evil.example/", "https://@cnb.cool/", "https://cnb.cool:80/",
            "https://docs.cnb.cool:8443/", "https://cnb.cool:0/", "https://cnb.cool:/",
            "https://example.com:8443/", "https://user@example.com/").forEach {
            assertFalse(it, isPublicWebUrl(it))
            assertEquals(it, PublicWebNavigation.BLOCKED, publicWebNavigation(it))
        }
    }

    @Test
    fun malformedEscapedAndControlCharacterUrlsAreBlocked() {
        listOf("", "not a URL", "https:///cnb.cool", "https://", "https://[cnb.cool/",
            "https://cnb.cool/%", "https://cnb.cool/%zz", "https://cnb.cool\\@evil.example/",
            "https://cnb.cool/\\path", " https://cnb.cool/", "https://cnb.cool/\nnext",
            "https://cnb.cool/\u0000", "https://cnb.cool/\u007f", "https://cnb.cool/\u202e",
            "https://cnb.cool/%0d%0a", "https://cnb.cool/%5Cevil", "https://cnb.cool/%00").forEach {
            assertFalse(it, isPublicWebUrl(it))
            assertEquals(it, PublicWebNavigation.BLOCKED, publicWebNavigation(it))
        }
    }
}
