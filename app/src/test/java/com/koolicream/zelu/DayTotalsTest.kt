package com.koolicream.zelu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// The evening and Sunday summaries and the widget's "Today": totals for one day or seven days, not a whole month.
class DayTotalsTest {
    private fun row(id: String, date: String, amount: Double, kind: Kind = Kind.EXPENSE, category: String = "Food") =
        Row(id, date, Math.round(amount * 100), Dir.DEBIT, "Shop $id", null, "", "BANK", "Bank 0000", kind, category, 0L)

    private val rows = listOf(
        row("a", "2026-12-28", 905.0),
        row("b", "2026-12-29", 300.0, category = "Travel"),
        row("c", "2026-12-29", 200.0),
        row("d", "2026-12-29", 50.0, kind = Kind.REFUND),          // a refund lowers its category
        row("e", "2026-12-21", 10_000.0),                          // eight days before: outside the week
        row("f", "2026-12-29", 999.0, kind = Kind.INCOME),         // money in is not spending
    )

    @Test
    fun oneDayIsJustThatDay() {
        val day = Analytics.categoryTotalsBetween(rows, "2026-12-29", "2026-12-29", "All")
        assertEquals(450.0, day.values.sum(), 0.001)
        assertEquals(300.0, day["Travel"]!!, 0.001)
        assertEquals(150.0, day["Food"]!!, 0.001)
    }

    @Test
    fun aQuietDayIsZero() {
        assertEquals(0.0, Analytics.categoryTotalsBetween(rows, "2026-12-30", "2026-12-30", "All").values.sum(), 0.001)
    }

    @Test
    fun theWeekIsSevenDaysEndingToday() {
        val week = Analytics.categoryTotalsBetween(rows, Dates.shiftDays("2026-12-29", -6), "2026-12-29", "All")
        assertEquals(1355.0, week.values.sum(), 0.001)
    }

    @Test
    fun eraseKnowsWhichSettingsAreZelus() {
        assertTrue(Storage.isZeluPref("zelu_profile"))
        assertTrue(Storage.isZeluPref("zelu_month"))
        assertTrue(Storage.isZeluPref("loan_terms"))
        assertTrue(Storage.isZeluPref("demo_zelu_prefs"))
        assertFalse(Storage.isZeluPref("androidx.work.util.preferences"))
    }
}
