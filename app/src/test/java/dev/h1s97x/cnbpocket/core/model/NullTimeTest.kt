package dev.h1s97x.cnbpocket.core.model

import dev.h1s97x.cnbpocket.core.json.CnbJson
import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NullTimeTest {

    @Test
    fun `repository list timestamp string is accepted`() {
        val repo = CnbJson.decodeFromString<RepoCard>(
            """{"path":"yjq/repo","name":"repo","last_updated_at":"2026-12-01T19:00:39Z"}""",
        )
        assertEquals("2026-12-01T19:00:39Z", repo.lastUpdatedAt?.time)
        assertTrue(repo.lastUpdatedAt?.valid == true)
        assertEquals("2026-12-01", repo.lastUpdatedAt?.displayText())
    }

    @Test
    fun `repository detail timestamp object is accepted`() {
        val time = CnbJson.decodeFromString<NullTime>(
            """{"time":"2026-12-01T19:00:39Z","valid":true}""",
        )
        assertEquals("2026-12-01", time.displayText())
    }

    @Test
    fun `null and invalid timestamps are safe`() {
        val time = CnbJson.decodeFromString<NullTime>("""{"time":"","valid":false}""")
        assertFalse(time.valid)
        assertEquals("—", time.displayText())
    }
}
