package io.github.paisupervip.hexdrive

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * The care text an owner reads is Thai. The distance unit `km` is the only ASCII the app
 * writes on screen, exactly as the odometer row writes it; every sentence around it is
 * Thai. Nothing here may go back to English.
 */
class MaintenanceTextTest {
    private fun assertThai(where: String, text: String) {
        val withoutUnits = text.replace("km", "")
        assertFalse("$where must not be English: $text", withoutUnits.any { it in 'a'..'z' || it in 'A'..'Z' })
        assertTrue("$where must be Thai: $text", text.any { it in '\u0E00'..'\u0E7F' })
    }

    @Test
    fun defaultCareItemNamesAreThai() {
        DEFAULT_CARE.forEach { assertThai("name", it.name) }
    }

    @Test
    fun distanceIntervalStatusIsThai() {
        val due = CareItem(1, "น้ำมันเครื่อง", everyKm = 10_000, everyMonths = null, lastKm = 0)
        assertThai("distance left", due.status(odometerKm = 5_000, now = 0).text)

        val over = CareItem(2, "น้ำมันเครื่อง", everyKm = 10_000, everyMonths = null, lastKm = 0)
        assertThai("distance overdue", over.status(odometerKm = 15_000, now = 0).text)
    }

    @Test
    fun monthIntervalStatusIsThai() {
        val now = System.currentTimeMillis()
        val lastMonth = Calendar.getInstance().apply { add(Calendar.MONTH, -1) }.timeInMillis
        assertThai("due now", CareItem(1, "หัวเทียน", null, 1, lastMillis = lastMonth).status(null, now).text)

        val longOverdue = CareItem(2, "หัวเทียน", null, 1, lastMillis = 0)
        assertThai("months overdue", longOverdue.status(null, now).text)

        val ahead = CareItem(3, "หัวเทียน", null, 12, lastMillis = now)
        assertThai("months left", ahead.status(null, now).text)
    }

    @Test
    fun notYetScheduledStatusIsThai() {
        val noOdometer = CareItem(1, "ไส้กรองอากาศ", everyKm = 10_000, everyMonths = null, lastKm = 0)
        assertThai("needs odometer", noOdometer.status(null, 0).text)

        val neverServiced = CareItem(2, "ไส้กรองอากาศ", everyKm = 10_000, everyMonths = null)
        assertThai("never serviced", neverServiced.status(null, 0).text)
    }
}
