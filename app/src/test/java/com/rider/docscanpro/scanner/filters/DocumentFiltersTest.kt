package com.rider.docscanpro.scanner.filters

import org.junit.Assert.assertEquals
import org.junit.Test

class DocumentFiltersTest {
    @Test fun grayscaleRemovesColor() {
        val output=DocumentFilters.apply(intArrayOf(0xFFFF0000.toInt()),1,1,DocumentFilter.GRAYSCALE)
        val c=output[0]
        assertEquals((c ushr 16) and 255,(c ushr 8) and 255)
        assertEquals((c ushr 8) and 255,c and 255)
    }
    @Test fun originalReturnsIndependentCopy() {
        val input=intArrayOf(0xFF123456.toInt())
        val output=DocumentFilters.apply(input,1,1,DocumentFilter.ORIGINAL)
        assertEquals(input[0],output[0])
        assert(output !== input)
    }
}
