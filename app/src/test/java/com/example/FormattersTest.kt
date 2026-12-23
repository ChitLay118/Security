package com.example

import com.example.core.common.Formatters
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun `formatBytes formats bytes kilobytes megabytes and gigabytes`() {
        assertEquals("0 B", Formatters.formatBytes(0L))
        assertEquals("512 B", Formatters.formatBytes(512L))
        assertEquals("2 KB", Formatters.formatBytes(2048L))
        assertEquals("1.5 MB", Formatters.formatBytes((1.5 * 1024 * 1024).toLong()))
        assertEquals("2.0 GB", Formatters.formatBytes(2L * 1024L * 1024L * 1024L))
    }

    @Test
    fun `formatDuration formats seconds minutes and hours`() {
        assertEquals("0s", Formatters.formatDuration(0L))
        assertEquals("45s", Formatters.formatDuration(45_000L))
        assertEquals("2m 5s", Formatters.formatDuration(125_000L))
        assertEquals("1h 1m", Formatters.formatDuration(3_660_000L))
    }

    @Test
    fun `formatPercent clamps out-of-range fractions`() {
        assertEquals("0%", Formatters.formatPercent(-0.2f))
        assertEquals("50%", Formatters.formatPercent(0.5f))
        assertEquals("100%", Formatters.formatPercent(1.4f))
    }
}
