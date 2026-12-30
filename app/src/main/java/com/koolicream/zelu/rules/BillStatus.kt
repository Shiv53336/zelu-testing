package com.koolicream.zelu

// What state a bill is in: one rule for Bills, Home's safe-to-spend line and the count on the Bills tab.

internal enum class BillStatus { PAID, LET_GO, LATE, TODAY, SOON, LATER }

/** Ticked by you, or matched to a payment ([auto]). Your own tick, either way, always wins. */
internal fun billPaid(r: Reminder, marks: Map<String, Boolean>, auto: Set<String>): Boolean = marks[r.id] ?: (r.id in auto || r.done)

/**
 * SOON is the next 3 days. A bill more than 30 days overdue that nobody paid or marked is LET_GO: it leaves the open list
 * and is never counted or shown as paid.
 */
internal fun billStatus(r: Reminder, marks: Map<String, Boolean>, auto: Set<String>, today: String): BillStatus {
    if (billPaid(r, marks, auto)) return BillStatus.PAID
    if (marks[r.id] == null && r.dueDate < Dates.shiftDays(today, -30)) return BillStatus.LET_GO
    val days = Dates.daysBetween(today, r.dueDate)
    return when { days < 0 -> BillStatus.LATE; days == 0 -> BillStatus.TODAY; days <= 3 -> BillStatus.SOON; else -> BillStatus.LATER }
}

/** How many bills are late or due today: the count on the Bills tab. */
internal fun billsNeedingYou(bills: List<Reminder>, marks: Map<String, Boolean>, auto: Set<String>, today: String): Int =
    bills.count { r -> billStatus(r, marks, auto, today).let { it == BillStatus.LATE || it == BillStatus.TODAY } }

/** Every bill Zelu knows of, as Bills lists them: from SMS, added by you, your plan, loan EMIs and spotted repeats. */
internal fun allBills(ctx: android.content.Context, sms: List<Reminder>, rows: List<Row>, today: String): List<Reminder> =
    scheduledDues(ctx, sms, rows, today).map { r -> shownAmount(r, rows).let { if (it != r.amount) r.copy(amount = it) else r } }
