package com.koolicream.zelu

// Revamp Payments: the shared period (state.period / state.month, same as Home, Insights and Bills),
// Spent / Money in / count, "N to sort", then the period's payments grouped by day on a time rail.

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PayGold = Color(0xFFC8A04E)
private val Tnum = TextStyle(fontFeatureSettings = "tnum")

private fun periodName(period: String, month: String) = when (period) {
    "3m" -> "3 months"; "6m" -> "6 months"; "year" -> Dates.today().take(4); else -> Dates.monthLong(month)
}

private fun dayName(d: String): String {
    val today = Dates.today()
    return when (d) { today -> "Today"; Dates.shiftDays(today, -1) -> "Yesterday"; else -> prettyDate(d) }
}

@Composable
internal fun PaymentsPage(state: AppState, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val f = Analytics.Filter(state.period, state.month, "", "", "All")
    val list = remember(state.rows, f) { Analytics.filter(state.rows, f).filter { it.kind != Kind.IGNORE }.newestFirst() }
    var onlyUnsorted by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf(false) }
    val unsorted = list.count { it.kind == Kind.EXPENSE && it.category == "Unknown" }
    if (unsorted == 0) onlyUnsorted = false
    val spent = list.filter { it.kind == Kind.EXPENSE && it.id !in Analytics.notCounted }.rupees()
    val moneyIn = list.filter { it.kind == Kind.INCOME && it.id !in Analytics.notCounted }.rupees()
    val shown = if (onlyUnsorted) list.filter { it.kind == Kind.EXPENSE && it.category == "Unknown" } else list
    val days = remember(shown) { shown.groupBy { it.date }.toList() }

    LazyColumn(modifier.fillMaxSize().background(ZColor.Paper), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp)) {
        item { PeriodHeader(state) { sheet = true } }
        if (list.isEmpty()) {
            item { EmptyPayments(periodName(state.period, state.month), onAdd) }
            return@LazyColumn
        }
        item {
            Row(Modifier.fillMaxWidth().padding(4.dp, 8.dp, 4.dp, 16.dp)) {
                Stat("Spent", money(spent), ZColor.Ink, Modifier.weight(1f))
                Stat("Money in", "+" + money(moneyIn), ZColor.Income, Modifier.weight(1f))
                Stat("Payments", groupIndian(list.size.toLong()), ZColor.Ink, Modifier.weight(0.7f), end = true)
            }
        }
        if (unsorted > 0) item {
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(PayGold.copy(alpha = 0.14f))
                .clickable { onlyUnsorted = !onlyUnsorted }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                PhTile(PhMore.Question, PayGold, PhMove.RISE, play = unsorted.toLong(), tileSize = 40.dp, iconSize = 20.dp, corner = 12.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("$unsorted to sort", color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Tell Zelu what these were", color = ZColor.Muted, fontSize = 13.sp)
                }
                Text(if (onlyUnsorted) "Show all" else "Sort", color = ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        items(days, key = { it.first }) { (day, rows) ->
            Column {
                Row(Modifier.fillMaxWidth().padding(4.dp, 16.dp, 4.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(dayName(day), color = ZColor.Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    val s = rows.filter { it.kind == Kind.EXPENSE }.rupees()
                    if (s > 0) Text("Spent " + money(s), color = ZColor.Muted, fontSize = 13.sp, style = Tnum)
                }
                RecentCard(rows.map { r ->
                    val sec = TxnTime.secondsOf(r)
                    RecentPay(r.id.hashCode().toLong(), r.counterparty?.takeIf { it.isNotBlank() } ?: r.category, r.category, r.amount,
                        TxnTime.label(r), if (sec < 0) 0 else sec / 60,
                        unsorted = r.kind == Kind.EXPENSE && r.category == "Unknown", received = r.kind == Kind.INCOME)
                }) { p -> state.detailRow = rows.firstOrNull { it.id.hashCode().toLong() == p.id } }
            }
        }
    }
    if (sheet) PeriodSheet(state) { sheet = false }
}

@Composable private fun Stat(label: String, value: String, color: Color, modifier: Modifier, end: Boolean = false) =
    Column(modifier, horizontalAlignment = if (end) Alignment.End else Alignment.Start) {
        Text(label, color = ZColor.Muted, fontSize = 13.sp)
        Text(value, color = color, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, style = Tnum, maxLines = 1)
    }

/** ‹ December › — the label opens the period sheet. Arrows only for a single month; no going past this month. */
@Composable internal fun PeriodHeader(state: AppState, onOpen: () -> Unit) {
    val isMonth = state.period == "month"
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (isMonth) ArrowBtn(PhMore.CaretLeft, "Previous month", true) { state.month = Dates.shiftMonth(state.month, -1) }
        Box(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onOpen).padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center) {
            Text(periodName(state.period, state.month), color = ZColor.Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                textDecoration = TextDecoration.Underline)
        }
        if (isMonth) ArrowBtn(PhMore.CaretRight, "Next month", state.month < Dates.todayMonth()) { state.month = Dates.shiftMonth(state.month, 1) }
    }
}

@Composable private fun ArrowBtn(ic: PhIcon, label: String, enabled: Boolean, onClick: () -> Unit) =
    Box(Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).clickable(enabled = enabled, onClick = onClick).buttonLabel(label),
        contentAlignment = Alignment.Center) {
        val c = if (enabled) ZColor.Muted else ZColor.Muted.copy(alpha = 0.35f)
        Box(Modifier.size(16.dp)) {
            Icon(ic.tone, null, Modifier.fillMaxSize(), tint = c.copy(alpha = 0.2f)); Icon(ic.line, null, Modifier.fillMaxSize(), tint = c)
        }
    }

/** Month / 3 months / 6 months / Year, and for Month the last 12 months to pick from. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun PeriodSheet(state: AppState, onDone: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDone, containerColor = ZColor.Card) {
        Column(Modifier.padding(16.dp, 0.dp, 16.dp, 32.dp)) {
            Text("Show", color = ZColor.Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("month" to "Month", "3m" to "3 months", "6m" to "6 months", "year" to "Year").forEach { (k, l) ->
                    val on = state.period == k
                    Box(Modifier.weight(1f).heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp))
                        .background(if (on) ZColor.Ink else ZColor.Paper).clickable { state.period = k; if (k != "month") onDone() },
                        contentAlignment = Alignment.Center) {
                        Text(l, color = if (on) ZColor.Card else ZColor.Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            if (state.period == "month") {
                Spacer(Modifier.height(16.dp))
                Dates.recentMonths(Dates.todayMonth(), 12).reversed().chunked(3).forEach { row ->
                    Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { m ->
                            val on = m == state.month
                            Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (on) PayGold.copy(alpha = 0.2f) else Color.Transparent)
                                .clickable { state.month = m; onDone() }, contentAlignment = Alignment.Center) {
                                Text(Dates.monthLabel(m), color = ZColor.Ink, fontSize = 14.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun EmptyPayments(period: String, onAdd: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 24.dp).clip(RoundedCornerShape(24.dp)).background(ZColor.Card).padding(16.dp, 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(32.dp)) {
            Icon(PhMore.Receipt.tone, null, Modifier.fillMaxSize(), tint = ZColor.Ink.copy(alpha = 0.2f))
            Icon(PhMore.Receipt.line, null, Modifier.fillMaxSize(), tint = ZColor.Ink)
        }
        Spacer(Modifier.height(16.dp))
        Text("No payments in $period yet", color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text("They show up here as your SMS come in.", color = ZColor.Muted, fontSize = 13.sp)
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(16.dp)).background(ZColor.Ink).clickable(onClick = onAdd),
            contentAlignment = Alignment.Center) { Text("Add a payment", color = ZColor.Card, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
    }
}
