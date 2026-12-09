package dev.h1s97x.cnbpocket.ui.release

import org.junit.Assert.assertEquals
import org.junit.Test

class ReleaseFileSizeTest {
    @Test
    fun formatsBytes() {
        assertEquals("512 B", formatFileSize(512))
    }

    @Test
    fun formatsKilobytes() {
        assertEquals("1.5 KiB", formatFileSize(1536))
    }

    @Test
    fun formatsMegabytes() {
        assertEquals("2.0 MiB", formatFileSize(2L * 1024 * 1024))
    }

    @Test
    fun unknownSizeIsExplicit() {
        assertEquals("大小未知", formatFileSize(0))
    }
}
