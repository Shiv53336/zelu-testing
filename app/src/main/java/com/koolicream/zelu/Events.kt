package com.koolicream.zelu

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Events: a wedding, a trip. A payment keeps its own category (the saree stays Shopping) and can also belong to one
 * event, so the event's whole cost adds up across categories. Compose state, so pills and pages redraw on a change.
 */
object Events {
    var byId: Map<String, String> by mutableStateOf(emptyMap())
    /** True once saved events are read, so nothing guesses a trip that is already an event. */
    var ready by mutableStateOf(false)
    var budgets: Map<String, Double> by mutableStateOf(emptyMap())
    fun of(r: Row): String? = byId[r.id] ?: byId[r.id.substringBefore('#')]
    /** Every event, the most used first, with how many payments it has. */
    fun names(): List<Pair<String, Int>> = byId.values.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key to it.value }
}

/** Refunds you tied to one purchase: refund id -> purchase id. A purchase can have any number of them. */
object RefundFor {
    var byId: Map<String, String> by mutableStateOf(emptyMap())
    /** Purchase id -> rupees refunded, worked out once per refresh so list rows need not search. */
    var backById: Map<String, Double> by mutableStateOf(emptyMap())
    fun recompute(rows: List<Row>) {
        val amt = rows.associate { it.id to it.amount }
        backById = byId.entries.mapNotNull { (r, p) -> amt[r]?.let { p to it } }.groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }
    }
    fun purchaseOf(refund: Row, rows: List<Row>): Row? = byId[refund.id]?.let { p -> rows.firstOrNull { it.id == p } }
    fun refundsOf(purchase: Row, rows: List<Row>): List<Row> =
        if (byId.isEmpty()) emptyList() else rows.filter { byId[it.id] == purchase.id }.sortedBy { it.date }
    /** How much came back for this purchase, in rupees. */
    fun back(purchase: Row, rows: List<Row>): Double = refundsOf(purchase, rows).sumOf { it.amount }
}
