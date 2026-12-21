package com.example

import com.example.ui.screens.FLASH_BLIND_DURATION_MS
import com.example.ui.screens.FLASH_BLIND_FULL_WHITE_MS
import com.example.ui.screens.flashBlindAlpha
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashBlindTest {
    @Test
    fun duration_isExactlyThreeSeconds() {
        assertEquals(3_000L, FLASH_BLIND_DURATION_MS)
        assertTrue(flashBlindAlpha(FLASH_BLIND_DURATION_MS - 1) > 0f)
        assertEquals(0f, flashBlindAlpha(FLASH_BLIND_DURATION_MS))
        assertEquals(0f, flashBlindAlpha(FLASH_BLIND_DURATION_MS + 1_000L))
    }

    @Test
    fun whiteOutThenGradualRecovery() {
        assertEquals(1f, flashBlindAlpha(0L))
        assertEquals(1f, flashBlindAlpha(FLASH_BLIND_FULL_WHITE_MS))
        val samples = listOf(1_000L, 1_500L, 2_000L, 2_500L, 2_999L).map(::flashBlindAlpha)
        assertTrue(samples.all { it in 0f..1f })
        assertTrue(samples.zipWithNext().all { (earlier, later) -> later < earlier })
    }
}
