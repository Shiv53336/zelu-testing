package com.koolicream.zelu

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// One shared period for Home, Payments, Insights and Bills. It is AppState's existing `period` ("month", "3m", "6m",
// "year") and `month` ("2026-12"); nothing new is stored. A range always ends with the running month.

internal val InGold = Color(0xFFC8A04E)
internal val RevInk get() = if (ZTheme.dark) Color(0xFFF2F2F2) else Color(0xFF141414)

internal object Period {
    private val SHORT = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    fun short(m: String) = SHORT[m.substring(5, 7).toInt() - 1]
    fun isRange(p: String) = p == "3m" || p == "6m" || p == "year"
    /** The months in the period, oldest first. */
    fun months(p: String, month: String): List<String> {
        val now = Dates.todayMonth()
        return when (p) {
            "3m" -> Analytics.monthsUpTo(now, 3)
            "6m" -> Analytics.monthsUpTo(now, 6)
            "year" -> Analytics.monthsUpTo(now, now.substring(5, 7).toInt())
            else -> listOf(month)
        }
    }
    /** "Jul – Dec" for a range, the month's long name for a month. */
    fun name(p: String, month: String): String = months(p, month).let { m ->
        if (isRange(p)) short(m.first()) + " – " + short(m.last()) else Dates.monthLong(month)
    }
    fun title(p: String, month: String) = when {
        p == "year" -> Dates.todayMonth().take(4)
        isRange(p) -> name(p, month) + " " + Dates.todayMonth().take(4)
        else -> Dates.monthLong(month) + " " + month.take(4)
    }
    fun subtitle(p: String, month: String): String = when (p) {
        "3m", "6m" -> "${p.dropLast(1)} months, up to today"
        "year" -> "Jan – " + short(Dates.todayMonth())
        else -> MonthCycle.range(month).let { (a, b) ->
            val end = if (month == Dates.todayMonth()) Dates.today() else b
            "${a.substring(8).toInt()} ${short(a)} – ${end.substring(8).toInt()} ${short(end)}"
        }
    }
}

/** Spending (less refunds tied to a purchase) between two dates, as Home counts it. */
internal fun spendBetween(rows: List<Row>, from: String, to: String): Double =
    Analytics.summarize(rows.filter { it.date in from..to }).spent

internal fun monthSpend(rows: List<Row>, month: String) = MonthCycle.range(month).let { spendBetween(rows, it.first, it.second) }

/** The rows that count as spending, honouring "Exclude EMI". */
internal fun spendRowsOf(s: AppState) = s.rows.filter { (it.kind == Kind.EXPENSE || Analytics.isPairedRefund(it)) && !(s.excludeEmi && it.category == "EMI") }

/** ₹45.6K, ₹2.99L: the short form the charts use. */
internal fun kMoney(v: Double) = when {
    v >= 1e5 -> "₹" + String.format(java.util.Locale.US, "%.2f", v / 1e5) + "L"
    v >= 1e3 -> "₹" + String.format(java.util.Locale.US, "%.1f", v / 1e3) + "K"
    else -> money(v)
}

@Composable internal fun RoundIconButton(icon: PhIcon, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).alpha(if (enabled) 1f else 0.4f).clip(CircleShape).background(ZColor.Card)
        .clickable(enabled = enabled, role = Role.Button) { onClick() }.semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Icon(icon.line, null, tint = RevInk, modifier = Modifier.size(18.dp))
    }
}

/** Arrows step the month; the title opens the period sheet. */
@Composable internal fun PeriodPicker(s: AppState) {
    val p = if (Period.isRange(s.period)) s.period else "month"
    val now = Dates.todayMonth()
    val first = remember(s.rows) { s.rows.minOfOrNull { it.date }?.let { MonthCycle.monthOf(it) } ?: now }
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RoundIconButton(PhMore.CaretLeft, "Previous month", p == "month" && s.month > first) { s.month = Dates.shiftMonth(s.month, -1); s.daySel = 0 }
        Column(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { open = true }
            .semantics { contentDescription = "Change period, " + Period.title(p, s.month) }, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(Period.title(p, s.month), color = ZColor.Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(Period.subtitle(p, s.month) + "  ▾", color = ZColor.Muted, fontSize = 13.sp)
        }
        RoundIconButton(PhMore.CaretRight, "Next month", p == "month" && s.month < now) { s.month = Dates.shiftMonth(s.month, 1); s.daySel = 0 }
    }
    if (open) PeriodSheet(s, p) { open = false }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable private fun PeriodSheet(s: AppState, p: String, close: () -> Unit) {
    val rows = remember(s.rows, s.excludeEmi) { spendRowsOf(s) }
    val months = remember(rows) { Analytics.monthsUpTo(Dates.todayMonth(), 12) }
    val totals = remember(rows) { months.map { monthSpend(rows, it) } }
    val usual = totals.dropLast(1).filter { it > 0 }.let { if (it.isEmpty()) 0.0 else it.average() }
    val max = (totals.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    ZSheet(close) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Text("Period", color = ZColor.Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ZColor.Paper).padding(4.dp)) {
                listOf("month" to "Month", "3m" to "3 months", "6m" to "6 months", "year" to "Year").forEach { (k, v) ->
                    val on = k == p
                    Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(10.dp)).background(if (on) ZColor.Card else Color.Transparent)
                        .clickable(role = Role.RadioButton) { s.period = k; if (k != "month") { s.month = Dates.todayMonth(); close() } }, contentAlignment = Alignment.Center) {
                        Text(v, color = if (on) ZColor.Ink else ZColor.Muted, fontSize = 14.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            LazyVerticalGrid(GridCells.Fixed(3), Modifier.heightIn(max = 420.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(months.indices.toList()) { i ->
                    val m = months[i]; val sel = p == "month" && m == s.month; val hi = usual > 0 && totals[i] > usual * 1.1
                    Column(Modifier.clip(RoundedCornerShape(14.dp)).background(if (sel) Color(0xFF141414) else ZColor.Paper)
                        .clickable { s.period = "month"; s.month = m; s.daySel = 0; close() }.padding(12.dp)
                        .semantics { contentDescription = Dates.monthLong(m) + ", " + money(totals[i]) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(Period.short(m), color = if (sel) Color.White.copy(alpha = 0.7f) else ZColor.Muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            if (i == months.lastIndex) Text("Now", color = Color(0xFF141414), fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.background(InGold, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 1.dp))
                        }
                        Text(kMoney(totals[i]), color = if (sel) Color.White else ZColor.Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(ZColor.Line)) {
                            Box(Modifier.fillMaxWidth((totals[i] / max).toFloat()).fillMaxHeight().background(if (hi) Color(0xFFD93C3C) else if (sel) InGold else ZColor.Muted))
                        }
                    }
                }
            }
            if (usual > 0) Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp, 4.dp).background(Color(0xFFD93C3C), CircleShape))
                Text("  Over your usual ${kMoney(usual)} a month", color = ZColor.Muted, fontSize = 12.sp)
            }
        }
    }
}
