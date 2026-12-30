package com.koolicream.zelu

// Who owes whom: plain sums over the payments, no screen code.

/** One person's money with you: what is left of what you lent them, and of what you borrowed from them. */
internal class PersonBalance(val name: String, val lent: Double, val lentLeft: Double, val borrowed: Double, val borrowedLeft: Double, val splits: Int) {
    val net: Double get() = lentLeft - borrowedLeft
}

/** Every person you lent to or borrowed from (splits included), with repayments taken off. All time, so balances stay right. */
internal fun personBalances(allRows: List<Row>, repaid: Map<String, Double>): List<PersonBalance> {
    fun who(r: Row) = r.counterparty?.takeIf { it.isNotBlank() } ?: "Someone"
    // One person per name however it was typed ("Ravi", "ravi "), shown with the spelling used most.
    fun key(r: Row) = who(r).lowercase().trim()
    val lent = allRows.filter { it.kind == Kind.LENT }.groupBy { key(it) }
    val borrowed = allRows.filter { it.kind == Kind.BORROWED }.groupBy { key(it) }
    return (lent.keys + borrowed.keys).map { key ->
        val shown = (lent[key].orEmpty() + borrowed[key].orEmpty()).groupingBy { who(it).trim() }.eachCount().maxByOrNull { it.value }?.key ?: key
        val l = lent[key].orEmpty().rupees(); val b = borrowed[key].orEmpty().rupees()
        val p = key
        PersonBalance(shown, l, (l - (repaid[key] ?: 0.0)).coerceAtLeast(0.0), b, (b - (repaid["b:$key"] ?: 0.0)).coerceAtLeast(0.0),
            lent[p].orEmpty().count { it.id.contains('#') })
    }.sortedWith(compareByDescending<PersonBalance> { kotlin.math.abs(it.net) > 0.5 }.thenByDescending { kotlin.math.abs(it.net) })
}
