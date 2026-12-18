package com.bitstream.app.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class NetworkFormatTest {

    @Test
    fun mbpsConvertsBytesAndTime() {
        // 1.5 MB in 1.5 s is 8 Mbps.
        assertEquals(8.0, NetworkFormat.mbps(1_500_000, 1_500), 0.001)
        assertEquals(0.0, NetworkFormat.mbps(1_500_000, 0), 0.001)
    }

    @Test
    fun bytesPerSecondHandlesWindowsAndBadDeltas() {
        assertEquals(2_048L, NetworkFormat.bytesPerSecond(2_048, 1_000))
        assertEquals(0L, NetworkFormat.bytesPerSecond(2_048, 0))
        assertEquals(0L, NetworkFormat.bytesPerSecond(-5, 1_000))
    }

    @Test
    fun speedFormatsEachScale() {
        assertEquals("512 B/s", NetworkFormat.speed(512))
        assertEquals("1.5 KB/s", NetworkFormat.speed(1_536))
        assertEquals("1.50 MB/s", NetworkFormat.speed(1_572_864))
    }

    @Test
    fun trafficFormatsEachScale() {
        assertEquals("512 B", NetworkFormat.traffic(512))
        assertEquals("1.5 KB", NetworkFormat.traffic(1_536))
        assertEquals("1.5 MB", NetworkFormat.traffic(1_572_864))
        assertEquals("-", NetworkFormat.traffic(-1))
    }

    @Test
    fun linkKbpsFormatsAndHidesUnknown() {
        assertEquals("-", NetworkFormat.linkKbps(0))
        assertEquals("512 Kbps", NetworkFormat.linkKbps(512))
        assertEquals("150.0 Mbps", NetworkFormat.linkKbps(150_000))
    }
}
