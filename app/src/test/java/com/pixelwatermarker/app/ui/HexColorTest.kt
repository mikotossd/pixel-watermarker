package com.pixelwatermarker.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HexColorTest {

    @Test
    fun parsesSixDigitHex() {
        assertEquals(0xFFFFD54F.toInt(), parseHexColor("#FFD54F"))
        assertEquals(0xFFFFD54F.toInt(), parseHexColor("ffd54f"))
        assertEquals(0xFFFFD54F.toInt(), parseHexColor("  #Ffd54f  "))
    }

    @Test
    fun rejectsInvalidInput() {
        assertNull(parseHexColor(""))
        assertNull(parseHexColor("#FFF"))
        assertNull(parseHexColor("#GGGGGG"))
        assertNull(parseHexColor("#FFFFFFF"))
    }

    @Test
    fun formatsBackToHex() {
        assertEquals("#FFD54F", formatHexColor(0xFFFFD54F.toInt()))
        assertEquals("#FFFFFF", formatHexColor(-1))
        assertEquals("#000000", formatHexColor(0xFF000000.toInt()))
    }

    @Test
    fun normalisesWhileTyping() {
        assertEquals("#FFD54F", normalizeHexInput("ffd54f"))
        assertEquals("#FF", normalizeHexInput("#f!f@"))
        assertEquals("#ABCDEF", normalizeHexInput("abcdef1234"))
    }
}
