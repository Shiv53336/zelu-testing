package com.koolicream.zelu

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
    fun title(p: String, month: String) = when (p) {
        "3m" -> "Last 3 months"
        "6m" -> "Last 6 months"
        "year" -> "This year"
        else -> Dates.monthLong(month) + " " + month.take(4)
    }
    fun subtitle(p: String, month: String): String = if (isRange(p)) name(p, month) + " " + Dates.todayMonth().take(4)
    else MonthCycle.range(month).let { (a, b) ->
        val end = if (month == Dates.todayMonth()) Dates.today() else b
        if (short(a) == short(end)) "${a.substring(8).toInt()} – ${end.substring(8).toInt()} ${short(end)}"
        else "${a.substring(8).toInt()} ${short(a)} – ${end.substring(8).toInt()} ${short(end)}"
    }
}

private object PerIc {
    val CaretDown by lazy { PhIcon(phVec("PerCaretDownT", "M208,96l-80,80L48,96Z"), phVec("PerCaretDownL", "M215.39,92.94A8,8,0,0,0,208,88H48a8,8,0,0,0-5.66,13.66l80,80a8,8,0,0,0,11.32,0l80-80A8,8,0,0,0,215.39,92.94ZM128,164.69,67.31,104H188.69Z")) }
    val Check by lazy { PhIcon(phVec("PerCheckT", "M232,56V200a16,16,0,0,1-16,16H40a16,16,0,0,1-16-16V56A16,16,0,0,1,40,40H216A16,16,0,0,1,232,56Z"), phVec("PerCheckL", "M205.66,85.66l-96,96a8,8,0,0,1-11.32,0l-40-40a8,8,0,0,1,11.32-11.32L104,164.69l90.34-90.35a8,8,0,0,1,11.32,11.32Z")) }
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
        RoundIconButton(PhMore.CaretLeft, if (p == "month") "Previous month" else "Previous month, not available for ranges", p == "month" && s.month > first) { s.month = Dates.shiftMonth(s.month, -1); s.daySel = 0 }
        Column(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { open = true }
            .semantics { contentDescription = "Change period, " + Period.title(p, s.month) }, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(Period.title(p, s.month), color = ZColor.Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(Period.subtitle(p, s.month), color = ZColor.Muted, fontSize = 13.sp)
                Spacer(Modifier.width(4.dp))
                Box(Modifier.size(12.dp)) {
                    Icon(PerIc.CaretDown.tone, null, tint = InGold.copy(alpha = 0.6f), modifier = Modifier.size(12.dp))
                    Icon(PerIc.CaretDown.line, null, tint = ZColor.Muted, modifier = Modifier.size(12.dp))
                }
            }
        }
        RoundIconButton(PhMore.CaretRight, if (p == "month") "Next month" else "Next month, not available for ranges", p == "month" && s.month < now) { s.month = Dates.shiftMonth(s.month, 1); s.daySel = 0 }
    }
    if (open) PeriodSheet(s, p) { open = false }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable private fun PeriodSheet(s: AppState, p: String, close: () -> Unit) {
    ZSheet(close) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Text("Period", color = ZColor.Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp))
            listOf("month" to "By month", "3m" to "Last 3 months", "6m" to "Last 6 months", "year" to "This year").forEach { (k, v) ->
                val on = k == p
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.RadioButton) {
                        if (k != p) { s.period = k; s.daySel = 0; if (k != "month") s.month = Dates.todayMonth() }
                        close()
                    }.semantics { contentDescription = v + if (on) ", selected" else "" }.padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(v, color = ZColor.Ink, fontSize = 16.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f))
                    if (on) Box(Modifier.size(20.dp)) {
                        Icon(PerIc.Check.tone, null, tint = InGold.copy(alpha = 0.3f), modifier = Modifier.size(20.dp))
                        Icon(PerIc.Check.line, null, tint = RevInk, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
