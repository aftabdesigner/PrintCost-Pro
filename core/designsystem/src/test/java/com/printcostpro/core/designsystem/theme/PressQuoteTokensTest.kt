package com.printcostpro.core.designsystem.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class PressQuoteTokensTest {
    @Test
    fun officialTokens_matchDesignPack() {
        assertEquals(0xFFF4F3EC, PressQuoteTokens.LIGHT_BG)
        assertEquals(0xFF193FEB, PressQuoteTokens.LIGHT_ACCENT)
        assertEquals(0xFF111413, PressQuoteTokens.DARK_BG)
        assertEquals(0xFF9DB7FF, PressQuoteTokens.DARK_ACCENT)
        assertEquals(0xFFDBFF46, PressQuoteTokens.ACID)
        assertEquals(0xFF214CFF, PressQuoteTokens.VIOLET_START)
        assertEquals(0xFF1236DE, PressQuoteTokens.VIOLET_END)
        assertEquals(0xFF16201D, PressQuoteTokens.MIDNIGHT_START)
        assertEquals(0xFF101412, PressQuoteTokens.MIDNIGHT_END)
    }
}
