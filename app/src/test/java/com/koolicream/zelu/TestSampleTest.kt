package com.koolicream.zelu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// "Zelu Test" shows only its made-up messages, so every one of them must be read, and a day must read the same tomorrow.
class TestSampleTest {
    private val now = 1798639200000L   // 2026-12-30, 7:30 PM India time

    @Test
    fun everySampleMessageIsRead() {
        val problems = ArrayList<String>()
        val cats = HashMap<String, Int>()
        val bills = HashSet<String>()
        for (m in TestSample.messages(now)) {
            if (!Parser.isFinancialSender(m.address) || Parser.hasSuspiciousLink(m.body, m.address)) { problems.add("skipped: ${m.address} " + m.body.take(80)); continue }
            Parser.nextReminder(m.body, m.date, m.address)?.let { bills.add(it.counterparty ?: it.account) }
            val t = Parser.parseSms(m.body, m.date, m.address)
            if (t == null) {
                if (Parser.parseBalance(m.body, m.date, m.address) != null) continue
                Parser.parseMandate(m.body, m.date, m.address)?.let { if (it.nextDate == null) problems.add("no next date: " + m.body.take(80)); bills.add(it.merchant) }
                    ?: Parser.parseReminder(m.body, m.date, m.address)?.let { bills.add(it.counterparty ?: it.account) }
                    ?: problems.add("not read: " + m.body.take(80))
                continue
            }
            val r = Classifier.classify(t, emptyList())
            if (r.category == "Unknown" && "KULKARNI" !in m.body && "NAIR" !in m.body && "PATIL" !in m.body) problems.add("Unknown category: " + m.body.take(80))
            cats[r.category] = (cats[r.category] ?: 0) + 1
        }
        println("Sample categories: $cats\nBills: $bills")
        assertEquals(problems.distinct().joinToString("\n"), 0, problems.size)
        for (c in listOf("Food", "Groceries", "Shopping", "Fuel", "Bills", "Income", "Card bill", "Refund", "EMI", "Entertainment", "Investment"))
            assertTrue("sample shows $c", (cats[c] ?: 0) > 0)
        assertTrue("cards, a loan, bills and subscriptions to come: $bills", bills.size >= 9)
    }

    @Test
    fun aDayReadsTheSameTheNextDay() {
        val today = TestSample.messages(now).map { it.date to it.body }.toSet()
        val tomorrow = TestSample.messages(now + 86_400_000L).filter { it.date <= now }.map { it.date to it.body }.toSet()
        val from = now - 200L * 86_400_000L
        assertEquals(today.filter { it.first > from }.toSet(), tomorrow.filter { it.first > from }.toSet())
    }
}
