package com.koolicream.zelu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// The rules that used to live inside the old screens: what state a bill is in, what is safe to spend a day, who owes whom,
// and what a loan's EMI is.
class HomeRulesTest {
    private val today = "2026-12-20"
    private fun bill(id: String, due: String, amount: Double, name: String = "Gym", account: String = "", done: Boolean = false, recurring: Boolean = false) =
        Reminder(id, due, amount, null, name, account, recurring, "", "manual", done)
    private fun row(id: String, date: String, amount: Double, who: String? = "Shop", kind: Kind = Kind.EXPENSE, dir: Dir = Dir.DEBIT, cat: String = "Food", account: String = "HDFC 1234", ms: Long = 0) =
        Row(id, date, paiseOf(amount), dir, who, null, "", "HDFCBK", account, kind, cat, ms)

    // ---- bill status ----
    private fun st(b: Reminder, marks: Map<String, Boolean> = emptyMap(), auto: Set<String> = emptySet()) = billStatus(b, marks, auto, today)

    @Test fun aBillGoesFromLaterToSoonToTodayToLate() {
        assertEquals(BillStatus.LATER, st(bill("a", "2026-12-24", 500.0)))
        assertEquals(BillStatus.SOON, st(bill("a", "2026-12-23", 500.0)))
        assertEquals(BillStatus.SOON, st(bill("a", "2026-12-21", 500.0)))
        assertEquals(BillStatus.TODAY, st(bill("a", today, 500.0)))
        assertEquals(BillStatus.LATE, st(bill("a", "2026-12-19", 500.0)))
    }

    @Test fun aBillIsPaidWhenTickedMatchedOrStoredAsDone() {
        assertEquals(BillStatus.PAID, st(bill("a", today, 500.0), mapOf("a" to true)))
        assertEquals(BillStatus.PAID, st(bill("a", today, 500.0), auto = setOf("a")))
        assertEquals(BillStatus.PAID, st(bill("a", today, 500.0, done = true)))
    }

    @Test fun yourOwnTickWinsOverAMatch() {
        assertEquals(BillStatus.LATE, st(bill("a", "2026-12-10", 500.0, done = true), mapOf("a" to false), setOf("a")))
    }

    @Test fun aBillMoreThanThirtyDaysLateIsLetGoButNeverCalledPaid() {
        assertEquals(BillStatus.LATE, st(bill("a", "2026-11-20", 500.0)))
        assertEquals(BillStatus.LET_GO, st(bill("a", "2026-11-19", 500.0)))
        assertEquals(BillStatus.LATE, st(bill("a", "2026-10-01", 500.0), mapOf("a" to false)))
    }

    @Test fun theCountOnBillsIsLateAndDueToday() {
        val bills = listOf(bill("late", "2026-12-18", 1.0), bill("today", today, 1.0), bill("soon", "2026-12-22", 1.0), bill("paid", today, 1.0), bill("old", "2026-10-01", 1.0))
        assertEquals(2, billsNeedingYou(bills, mapOf("paid" to true), emptySet(), today))
    }

    @Test fun aPaymentToTheSameNameSettlesABill() {
        val b = bill("a", "2026-12-18", 999.0, "Jio Fiber")
        assertEquals(setOf("a"), autoSettledReminders(listOf(b), listOf(row("p", "2026-12-17", 999.0, "JIO FIBER"))))
        assertEquals(emptySet<String>(), autoSettledReminders(listOf(b), listOf(row("p", "2026-12-17", 899.0, "JIO FIBER"))))
        assertEquals(emptySet<String>(), autoSettledReminders(listOf(b), listOf(row("p", "2026-12-01", 999.0, "JIO FIBER"))))
    }

    // ---- safe to spend ----
    @Test fun theMocksOwnNumbers() {
        val bills = listOf(6000.0, 3500.0, 2140.0, 1299.0, 905.0, 334.0).mapIndexed { i, a -> bill("b$i", "2026-12-2${i + 1}", a) }
        val s = safeToSpend(60000.0, 42180.0, bills, emptyMap(), emptySet(), today, "2026-12-29")!!
        assertEquals(17820.0, s.left, 0.0); assertEquals(14178.0, s.bills, 0.0); assertEquals(6, s.billCount)
        assertEquals(9, s.days); assertEquals(3642.0, s.rest, 0.0); assertEquals(404L, s.perDay); assertFalse(s.short)
    }

    @Test fun cardBillsPaidBillsAndLaterMonthsAreLeftOut() {
        val bills = listOf(bill("card", "2026-12-23", 8000.0, "HDFC Card", "HDFC CC 1291"), bill("paid", "2026-12-22", 700.0), bill("next", "2027-01-02", 900.0), bill("gym", "2026-12-28", 1500.0))
        val s = safeToSpend(60000.0, 40000.0, bills, mapOf("paid" to true), emptySet(), today, "2026-12-29")!!
        assertEquals(1500.0, s.bills, 0.0); assertEquals(1, s.billCount)
    }

    @Test fun aLateBillStillHasToBePaidFromWhatIsLeft() {
        assertEquals(1500.0, safeToSpend(60000.0, 0.0, listOf(bill("a", "2026-12-15", 1500.0)), emptyMap(), emptySet(), today, "2026-12-29")!!.bills, 0.0)
    }

    @Test fun emisAreLeftOutOnlyWhenTheyAreLeftOutOfSpending() {
        val b = listOf(bill("e", "2026-12-25", 12000.0, "Home Loan EMI"))
        assertEquals(12000.0, safeToSpend(60000.0, 0.0, b, emptyMap(), emptySet(), today, "2026-12-29")!!.bills, 0.0)
        assertEquals(0.0, safeToSpend(60000.0, 0.0, b, emptyMap(), emptySet(), today, "2026-12-29", leaveOutEmis = true)!!.bills, 0.0)
    }

    @Test fun billsBiggerThanWhatIsLeftSaysHowShort() {
        val s = safeToSpend(60000.0, 55000.0, listOf(bill("a", "2026-12-25", 7000.0)), emptyMap(), emptySet(), today, "2026-12-29")!!
        assertTrue(s.short); assertEquals(-2000.0, s.rest, 0.0); assertEquals(0L, s.perDay)
    }

    @Test fun theLastDayOfTheMonthStillCountsAsOne() {
        assertEquals(1, safeToSpend(60000.0, 59000.0, emptyList(), emptyMap(), emptySet(), "2026-12-29", "2026-12-29")!!.days)
    }

    @Test fun noPlanMeansNoFigure() = assertNull(safeToSpend(0.0, 500.0, emptyList(), emptyMap(), emptySet(), today, "2026-12-29"))

    // ---- people ----
    @Test fun whatPeopleOweCountsRepaymentsAndJoinsSpellings() {
        val rows = listOf(row("1", today, 500.0, "Ravi", Kind.LENT), row("2", today, 300.0, "ravi ", Kind.LENT), row("3", today, 1000.0, "Meera", Kind.BORROWED, Dir.CREDIT))
        val p = personBalances(rows, mapOf("ravi" to 200.0, "b:meera" to 1000.0)).associateBy { it.name.lowercase().trim() }
        assertEquals(600.0, p.getValue("ravi").lentLeft, 0.0); assertEquals(600.0, p.getValue("ravi").net, 0.0)
        assertEquals(0.0, p.getValue("meera").borrowedLeft, 0.0)
    }

    @Test fun aRepaymentNeverMakesABalanceNegative() =
        assertEquals(0.0, personBalances(listOf(row("1", today, 500.0, "Ravi", Kind.LENT)), mapOf("ravi" to 900.0)).first().lentLeft, 0.0)

    // ---- loans ----
    private val emis = listOf("2026-09-05" to 12000.0, "2026-10-05" to 12000.0, "2026-11-05" to 12350.0, "2026-08-05" to 90000.0).mapIndexed { i, (d, a) -> row("e$i", d, a, "HDFC Loan 4321", cat = "EMI") }

    @Test fun theUsualEmiIsTheMiddleOfTheLastThree() { assertEquals(12000.0, usualEmiOf(emis), 0.0); assertEquals(0.0, usualEmiOf(emptyList()), 0.0) }
    @Test fun theNextEmiIsAMonthAfterTheLast() = assertEquals("2026-12-05", nextEmiDate(emis))
    @Test fun loansComeFromEmisAndFromAccountsYouMarked() {
        val rows = emis + row("x", today, 200.0) + row("k", today, 900.0, "Someone", account = "Kisetsu 77")
        assertEquals(setOf("HDFC Loan 4321", "Kisetsu 77"), loansIn(rows, mapOf("Kisetsu 77" to "loan", "HDFC 1234" to "savings")).keys)
    }

    // ---- bank cards ----
    private fun at(s: String) = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).apply { timeZone = Dates.IST }.parse(s)!!.time

    @Test fun theBanksOwnFigureIsNeverChanged() {
        val t = at("2026-12-20 13:05")
        val c = bankCards(mapOf("HDFC 1234" to (5000.0 to t)), emptySet(), emptyMap(), emptySet(), listOf(row("p", today, 900.0, ms = t + 60_000)), "Cash", today).single()
        assertEquals(5000.0, c.balance!!, 0.0); assertEquals("Updated 1:05 PM", c.foot); assertEquals("Savings •• 1234", c.sub); assertEquals("HDFC", c.name)
    }

    @Test fun aTypedBalanceMovesWithWhatYouAddAndSaysSo() {
        val t = at("2026-12-18 10:00"); val bal = mapOf("SBI" to (9000.0 to t))
        assertEquals("Balance you entered, 18 Dec", bankCards(bal, setOf(t), emptyMap(), emptySet(), emptyList(), "Cash", today).single().foot)
        val c = bankCards(bal, setOf(t), emptyMap(), emptySet(), listOf(row("p", today, 400.0, account = "SBI", ms = t + 1)), "Cash", today).single()
        assertEquals(8600.0, c.balance!!, 0.0); assertEquals("Counted from your entries", c.foot)
    }

    @Test fun cardsLoansHiddenAccountsAndBareCashStayOut() {
        val t = at("2026-12-19 10:00")
        val c = bankCards(mapOf("HDFC CC 1291" to (1.0 to t), "SBI Loan 777" to (1.0 to t), "ICICI 9" to (1.0 to t), "Axis 5" to (70.0 to t)), emptySet(), mapOf("Axis 5" to "savings"),
            setOf("ICICI 9"), listOf(row("c", today, 10.0, account = "Cash"), row("m", today, 10.0, account = "manual")), "Cash", today)
        assertEquals(listOf("Axis 5"), c.map { it.key }); assertEquals("Updated yesterday", c[0].foot)
    }

    @Test fun theFullestComesFirstAndAnUnknownBalanceLast() {
        val t = at("2026-12-15 10:00")
        val c = bankCards(mapOf("A 1" to (10.0 to t), "B 2" to (900.0 to t)), emptySet(), emptyMap(), emptySet(), listOf(row("p", today, 5.0, account = "C 3")), "Cash", today)
        assertEquals(listOf("B 2", "A 1", "C 3"), c.map { it.key }); assertNull(c[2].balance); assertEquals("Updated Tue 15 Dec", c[0].foot)
    }
}
