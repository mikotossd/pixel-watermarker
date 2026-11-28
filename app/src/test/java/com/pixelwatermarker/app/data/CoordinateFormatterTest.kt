package com.pixelwatermarker.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CoordinateFormatterTest {

    @Test
    fun formatsNorthernEasternPair() {
        assertEquals("22.31930°N  114.16940°E", CoordinateFormatter.format(22.3193, 114.1694))
    }

    @Test
    fun formatsSouthernWesternPair() {
        assertEquals("33.86880°S  70.61820°W", CoordinateFormatter.format(-33.8688, -70.6182))
    }

    @Test
    fun keepsFiveDecimals() {
        assertEquals("0.00000°N  0.00000°E", CoordinateFormatter.format(0.0, 0.0))
    }
}
