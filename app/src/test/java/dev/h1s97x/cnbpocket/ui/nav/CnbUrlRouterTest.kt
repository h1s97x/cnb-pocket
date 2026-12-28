package dev.h1s97x.cnbpocket.ui.nav

import dev.h1s97x.cnbpocket.ui.work.WorkType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CnbUrlRouterTest {

    @Test
    fun officialBusinessLinksResolveToNativeDestinations() {
        assertEquals(CnbDestination.Repo("org/repo"), CnbUrlRouter.parse("https://cnb.cool/org/repo"))
        assertEquals(CnbDestination.Repo("cnb/plugins/market"), CnbUrlRouter.parse("https://cnb.cool/cnb/plugins/market"))
        assertEquals(CnbDestination.Repo("org/repo"), CnbUrlRouter.parse("HTTPS://CNB.COOL:443/org/repo"))
        assertEquals(
            CnbDestination.WorkList("org/repo", WorkType.ISSUE),
            CnbUrlRouter.parse("https://cnb.cool/org/repo/-/issues"),
        )
        assertEquals(CnbDestination.Issue("org/repo", "42"), CnbUrlRouter.parse("https://cnb.cool/org/repo/-/issues/42"))
        assertEquals(
            CnbDestination.WorkList("org/repo", WorkType.PULL),
            CnbUrlRouter.parse("https://cnb.cool/org/repo/-/pulls"),
        )
        assertEquals(CnbDestination.Pull("org/repo", "7"), CnbUrlRouter.parse("https://cnb.cool/org/repo/-/pulls/7"))
        assertEquals(
            CnbDestination.Code("org/repo"),
            CnbUrlRouter.parse("https://cnb.cool/org/repo/-/tree/main?path=README.md#readme"),
        )
        assertEquals(
            CnbDestination.Code("org/repo"),
            CnbUrlRouter.parse("https://cnb.cool/org/repo/-/blob/main/README.md"),
        )
        assertEquals(CnbDestination.ReleaseList("org/repo"), CnbUrlRouter.parse("https://cnb.cool/org/repo/-/releases"))
        assertEquals(
            CnbDestination.ReleaseDetail("org/repo", "v1"),
            CnbUrlRouter.parse("https://cnb.cool/org/repo/-/releases/v1"),
        )
        assertEquals(CnbDestination.BuildList("org/repo"), CnbUrlRouter.parse("https://cnb.cool/org/repo/-/build/logs"))
        assertEquals(
            CnbDestination.BuildDetail("org/repo", "sn-1"),
            CnbUrlRouter.parse("https://cnb.cool/org/repo/-/build/status/sn-1"),
        )
        assertEquals(
            CnbDestination.BuildDetail("org/repo", "sn-1"),
            CnbUrlRouter.parse("https://cnb.cool/org/repo/-/build/logs/stage/sn-1/p1/s1"),
        )
        assertEquals(CnbDestination.Repo("a b/repo"), CnbUrlRouter.parse("https://cnb.cool/a%20b/repo"))
    }

    @Test
    fun docsAndOtherHttpsLinksGoToSystemBrowser() {
        for (url in listOf(
            "https://cnb.cool/explore",
            "https://cnb.cool/",
            "https://cnb.cool/org/repo/-/git/raw/HEAD/README.md",
            "https://cnb.cool.evil.example/org/repo",
            "https://www.cnb.cool/",
            "https://other.docs.cnb.cool/",
            "https://cnb.cool./",
            "https://example.com/help",
        )) {
            assertEquals(url, CnbDestination.External(url), CnbUrlRouter.parse(url))
        }
        for (url in listOf(
            "https://cnb.cool.evil.example/org/repo",
            "https://www.cnb.cool/",
            "https://other.docs.cnb.cool/",
            "https://cnb.cool./",
            "https://example.com/help",
        )) {
            assertFalse(url, CnbUrlRouter.isOfficialCnbUrl(url))
        }
        assertTrue(CnbUrlRouter.isOfficialCnbUrl("https://cnb.cool/org/repo"))
        assertTrue(CnbUrlRouter.isOfficialCnbUrl("https://docs.cnb.cool/zh/"))
        assertTrue(CnbUrlRouter.isOfficialCnbUrl("https://docs.cnb.cool:443/a%20b"))
    }

    @Test
    fun unsupportedSchemesAndLookalikesAreBlocked() {
        listOf(
            "http://cnb.cool", "file:///etc/passwd", "content://cnb.cool/path",
            "javascript:alert(1)", "data:text/html,test", "intent://cnb.cool/#Intent;end",
            "mailto:test@example.com", "//cnb.cool/path", "https://сnb.cool/",
        ).forEach { assertEquals(it, CnbDestination.Blocked, CnbUrlRouter.parse(it)) }
    }

    @Test
    fun userInfoNonDefaultPortsAndMalformedUrlsAreBlocked() {
        listOf(
            "https://user@cnb.cool/", "https://cnb.cool@evil.example/",
            "https://cnb.cool:80/org/repo", "https://docs.cnb.cool:8443/",
            "", "not a URL", "https:///cnb.cool", "https://",
            "https://[cnb.cool/", "https://cnb.cool/%", "https://cnb.cool/%zz",
            "https://cnb.cool\\@evil.example/", " https://cnb.cool/",
            "https://cnb.cool/\nnext", "https://cnb.cool/\u0000", "https://cnb.cool/%0d%0a",
            "https://cnb.cool/%5Cevil", "https://cnb.cool/%00",
        ).forEach { assertEquals(it, CnbDestination.Blocked, CnbUrlRouter.parse(it)) }
    }

    @Test
    fun encodedSlashInSegmentCannotInjectPath() {
        assertEquals(CnbDestination.Blocked, CnbUrlRouter.parse("https://cnb.cool/a%2Fb/repo"))
    }
}
