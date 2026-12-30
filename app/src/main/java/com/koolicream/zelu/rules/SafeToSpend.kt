package com.koolicream.zelu

import kotlin.math.floor

/**
 * Safe to spend a day: what is left of the month's plan, minus the bills still to be paid before the month ends, shared over
 * the days left. Card bills are left out, since those spends are already counted in "spent". It is worked out from the plan,
 * never from a bank balance, so it reads the same with and without bank SMS.
 */
internal data class SafeToSpend(
    val left: Double,      // plan minus spent
    val bills: Double,     // bills still due before the month ends
    val billCount: Int,
    val days: Int,         // days after today, at least 1
) {
    val rest: Double get() = left - bills
    val perDay: Long get() = floor(rest.coerceAtLeast(0.0) / days).toLong()
    val short: Boolean get() = rest < 0
}

/** Null without a plan. [leaveOutEmis]: EMIs are kept out of the month's spending, so they are kept out of its bills too. */
internal fun safeToSpend(plan: Double, spent: Double, bills: List<Reminder>, marks: Map<String, Boolean>, auto: Set<String>,
                         today: String, monthEnd: String, leaveOutEmis: Boolean = false): SafeToSpend? {
    if (plan <= 0) return null
    val due = bills.filter { r ->
        val t = dueType(r)
        t != DueType.CARD && !(leaveOutEmis && t == DueType.EMI) && r.dueDate <= monthEnd &&
            billStatus(r, marks, auto, today).let { it != BillStatus.PAID && it != BillStatus.LET_GO }
    }
    return SafeToSpend(plan - spent, due.sumOf { it.amount }, due.size, Dates.daysBetween(today, monthEnd).coerceAtLeast(1))
}
