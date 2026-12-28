package dev.h1s97x.cnbpocket.core.model

import dev.h1s97x.cnbpocket.core.json.CnbJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleaseTest {
    @Test
    fun browserUrlPrefersCorrectSpelling() {
        val asset = CnbJson.decodeFromString<ReleaseAsset>(
            """{"name":"app.apk","browser_download_url":"https://correct","brower_download_url":"https://legacy"}""",
        )
        assertEquals("https://correct", asset.browserUrl)
    }

    @Test
    fun legacyBrowserUrlIsAccepted() {
        val asset = CnbJson.decodeFromString<ReleaseAsset>(
            """{"name":"app.apk","brower_download_url":"https://legacy"}""",
        )
        assertEquals("https://legacy", asset.browserUrl)
    }

    @Test
    fun missingAssetFieldsAreSafe() {
        val asset = CnbJson.decodeFromString<ReleaseAsset>("{}")
        assertEquals("", asset.name)
        assertEquals(0, asset.size)
        assertNull(asset.browserUrl)
        assertEquals("application/octet-stream", asset.mimeType)
    }
}
