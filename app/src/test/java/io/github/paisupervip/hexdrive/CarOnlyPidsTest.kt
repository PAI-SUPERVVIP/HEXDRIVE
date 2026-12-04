package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.LIVE_ORDER
import io.github.paisupervip.hexdrive.obd.hex2
import io.github.paisupervip.hexdrive.obd.isKnownPid
import io.github.paisupervip.hexdrive.obd.isLivePid
import io.github.paisupervip.hexdrive.obd.knownPidIds
import io.github.paisupervip.hexdrive.obd.pidInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The live list offers only the 36 PIDs a motorcycle can have. The 65 car-only ones keep
 * their definitions (nothing is deleted) but are never offered, polled or logged.
 */
class CarOnlyPidsTest {
    /** What a motorcycle may report: the survey's keep set, user-confirmed. */
    private val motorcycle = setOf(
        0x03, 0x04, 0x05, 0x06, 0x07, 0x0B, 0x0C, 0x0D, 0x0E, 0x0F, 0x10, 0x11,
        0x12, 0x13, 0x14, 0x1C, 0x1F, 0x21, 0x24, 0x2C, 0x2E, 0x2F, 0x30, 0x31,
        0x33, 0x34, 0x42, 0x44, 0x46, 0x4D, 0x4E, 0x51, 0x5C, 0x5D, 0xA4, 0xA6,
    )

    /** Car-only hardware a motorcycle never has: definitions stay, offering stops. */
    private val carOnly = setOf(
        0x08, 0x09, 0x0A, 0x15, 0x16, 0x17, 0x18, 0x19, 0x1A, 0x1B, 0x1D, 0x1E,
        0x22, 0x23, 0x25, 0x26, 0x27, 0x28, 0x29, 0x2A, 0x2B, 0x2D, 0x32, 0x35,
        0x36, 0x37, 0x38, 0x39, 0x3A, 0x3B, 0x3C, 0x3D, 0x3E, 0x3F, 0x43, 0x45,
        0x47, 0x48, 0x49, 0x4A, 0x4B, 0x4C, 0x4F, 0x50, 0x52, 0x53, 0x54, 0x55,
        0x56, 0x57, 0x58, 0x59, 0x5A, 0x5B, 0x5E, 0x5F, 0x61, 0x62, 0x63, 0x64,
        0x66, 0x67, 0x68, 0x8E, 0xA2,
    )

    @Test
    fun everyDefinedPidIsOfferedOrCarOnly() {
        assertEquals(motorcycle, knownPidIds().filter(::isLivePid).toSet())
        assertEquals(carOnly, knownPidIds().filterNot(::isLivePid).toSet())
    }

    @Test
    fun theReferenceMotorcycleOrderIsNeverBlocked() {
        LIVE_ORDER.forEach { assertTrue("PID ${hex2(it)} must stay offered", isLivePid(it)) }
    }

    @Test
    fun carOnlyPidsKeepTheirDefinitions() {
        // Nothing is deleted: the row stops being offered, the definition survives.
        assertFalse(isLivePid(0x49))
        assertTrue(isKnownPid(0x49))
        assertEquals("Accelerator pedal D", pidInfo(0x49).name)
    }

    @Test
    fun bitmapAndReadinessHeadersStayOutOfTheLiveList() {
        listOf(0x00, 0x01, 0x02, 0x20, 0x40, 0x41, 0x60, 0x80, 0xA0, 0xC0, 0xE0)
            .forEach { assertFalse("PID ${hex2(it)} is a header", isLivePid(it)) }
    }
}
