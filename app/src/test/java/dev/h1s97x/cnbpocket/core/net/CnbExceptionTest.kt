package dev.h1s97x.cnbpocket.core.net

import java.io.IOException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class CnbExceptionTest {

    @Test
    fun networkErrorShowsActionableWordingWithoutLeakingRawCause() {
        val rawCause = UnknownHostException("api.cnb.cool: Name or service not known (10.0.0.7:443)")
        val error = CnbException.Network(rawCause)

        assertEquals("网络不可用或连接失败，请检查网络后重试。", error.message)
        assertFalse(error.message.contains("10.0.0.7"))
        assertFalse(error.message.contains("UnknownHostException"))
        assertFalse(error.message.contains("api.cnb.cool"))
        assertSame(rawCause, error.cause)
        assertTrue(error.isUncertainWrite)
    }

    @Test
    fun networkErrorStillTranslatesAsReadFailure() {
        val error: CnbException = CnbException.Network(IOException("connect timed out"))

        assertEquals("网络不可用或连接失败，请检查网络后重试。", error.message)
        assertTrue(error.isUncertainWrite)
        assertTrue(error is CnbException.Network)
    }
}
