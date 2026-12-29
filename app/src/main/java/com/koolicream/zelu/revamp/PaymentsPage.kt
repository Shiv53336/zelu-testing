package com.koolicream.zelu

// Revamp Payments: the shared period (state.period / state.month, same as Home, Insights and Bills),
// Spent / Money in / count, "N to sort", then the period's payments grouped by day on a time rail.

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PayGold = Color(0xFFC8A04E)
private val Tnum = TextStyle(fontFeatureSettings = "tnum")

private val PaySearch by lazy { PhIcon(phVec("SrT", "M192,112a80,80,0,1,1-80-80A80,80,0,0,1,192,112Z"),
    phVec("SrL", "M229.66,218.34l-50.07-50.06a88.11,88.11,0,1,0-11.31,11.31l50.06,50.07a8,8,0,0,0,11.32-11.32ZM40,112a72,72,0,1,1,72,72A72.08,72.08,0,0,1,40,112Z")) }
private val PayFunnel by lazy { PhIcon(phVec("FnT", "M213.85,61.34,152,128v66.66a8,8,0,0,1-3.56,6.66l-32,21.33A8,8,0,0,1,104,216V128L42.15,61.34A8,8,0,0,1,48,48H208A8,8,0,0,1,213.85,61.34Z"),
    phVec("FnL", "M230.6,49.53A15.81,15.81,0,0,0,216,40H40A16,16,0,0,0,28.19,66.76l.08.09L96,139.17V216a16,16,0,0,0,24.87,13.32l32-21.34A16,16,0,0,0,160,194.66V139.17l67.74-72.32.08-.09A15.8,15.8,0,0,0,230.6,49.53ZM146.18,130.58A8,8,0,0,0,144,136v58.66L112,216V136a8,8,0,0,0-2.16-5.47L40,56H216Z")) }
private val PayLock by lazy { PhIcon(phVec("LkT", "M216,96V208a8,8,0,0,1-8,8H48a8,8,0,0,1-8-8V96a8,8,0,0,1,8-8H208A8,8,0,0,1,216,96Z"),
    phVec("LkL", "M208,80H176V56a48,48,0,0,0-96,0V80H48A16,16,0,0,0,32,96V208a16,16,0,0,0,16,16H208a16,16,0,0,0,16-16V96A16,16,0,0,0,208,80ZM96,56a32,32,0,0,1,64,0V80H96ZM208,208H48V96H208V208Z")) }

/** How it was paid, from the row's own account and message: "UPI", "HDFC card", "Cash". */
private fun methodOf(r: Row): String {
    val a = r.account.trim()
    return when {
        a.contains(" CC") -> a.split(" ").first() + " card"
        Regex("\\bUPI\\b", RegexOption.IGNORE_CASE).containsMatchIn(r.raw) -> "UPI"
        a.equals("cash", ignoreCase = true) -> "Cash"
        a.isNotEmpty() -> a.split(" ").first()
        r.source == "manual" -> "Cash"
        else -> ""
    }
}

/** Opens Android's page for Zelu, where SMS reading is switched on (the same route Home's Allow uses). */
private fun openSmsSettings(ctx: android.content.Context) {
    try {
        ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.fromParts("package", ctx.packageName, null)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) { CrashLog.warn("PaymentsPage.allowSms", e) }
}

private fun dayName(d: String): String {
    val today = Dates.today()
    return when (d) { today -> "Today"; Dates.shiftDays(today, -1) -> "Yesterday"; else -> prettyDate(d) }
}

@Composable
internal fun PaymentsPage(state: AppState, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    // The shared period, plus the app's search and filters (the Filters dialog the Search and Filter buttons open).
    val f = Analytics.Filter(state.period, state.month, state.customFrom, state.customTo, state.account, state.type, state.cat)
    val q = state.query.trim().lowercase()
    val list = remember(state.rows, f, q) { Analytics.filter(state.rows, f).filter { r -> r.kind != Kind.IGNORE &&
        (q.isBlank() || (r.counterparty ?: "").lowercase().contains(q) || r.category.lowercase().contains(q) || r.amount.toLong().toString().contains(q)) }
        .newestFirst() }
    var onlyUnsorted by remember { mutableStateOf(false) }
    val unsorted = list.count { it.kind == Kind.EXPENSE && it.category == "Unknown" }
    if (unsorted == 0) onlyUnsorted = false
    val spent = list.filter { it.kind == Kind.EXPENSE && it.id !in Analytics.notCounted }.rupees()
    val moneyIn = list.filter { it.kind == Kind.INCOME && it.id !in Analytics.notCounted }.rupees()
    val shown = if (onlyUnsorted) list.filter { it.kind == Kind.EXPENSE && it.category == "Unknown" } else list
    val days = remember(shown) { shown.groupBy { it.date }.toList() }

    LazyColumn(modifier.fillMaxSize().background(ZColor.Paper), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Payments", color = ZColor.Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                RoundTone(PaySearch, "Search") { state.controlsOpen = true }
                Spacer(Modifier.width(8.dp))
                val on = state.query.isNotBlank() || state.type != "all" || state.cat != "All" || state.account != "All"
                RoundTone(PayFunnel, if (on) "Filter, on" else "Filter", dot = on) { state.controlsOpen = true }
            }
        }
        item { Box(Modifier.padding(bottom = 8.dp)) { PeriodPicker(state) } }
        if (list.isEmpty()) {
            item { EmptyPayments(state.smsOk, onAdd) { openSmsSettings(ctx) } }
            item { PrivacyLine() }
            return@LazyColumn
        }
        if (!state.smsOk) item {
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(ZColor.Card).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Only payments you added", color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Allow SMS reading and Zelu adds the rest.", color = ZColor.Muted, fontSize = 13.sp)
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.heightIn(min = 48.dp).clip(CircleShape).background(ZColor.Ink).clickable(role = Role.Button) { openSmsSettings(ctx) }
                    .padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    Text("Allow", color = ZColor.Card, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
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
                        unsorted = r.kind == Kind.EXPENSE && r.category == "Unknown", received = r.kind == Kind.INCOME, method = methodOf(r))
                }) { p -> state.detailRow = rows.firstOrNull { it.id.hashCode().toLong() == p.id } }
            }
        }
        item { PrivacyLine() }
    }
}

@Composable private fun Stat(label: String, value: String, color: Color, modifier: Modifier, end: Boolean = false) =
    Column(modifier, horizontalAlignment = if (end) Alignment.End else Alignment.Start) {
        Text(label, color = ZColor.Muted, fontSize = 13.sp)
        Text(value, color = color, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, style = Tnum, maxLines = 1)
    }

/** A round header button with a duotone icon; [dot] marks filters that are on. */
@Composable private fun RoundTone(ic: PhIcon, label: String, dot: Boolean = false, onClick: () -> Unit) =
    Box(Modifier.size(48.dp).clip(CircleShape).background(ZColor.Card).clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(20.dp)) {
            Icon(ic.tone, null, Modifier.fillMaxSize(), tint = ZColor.Ink.copy(alpha = 0.2f)); Icon(ic.line, null, Modifier.fillMaxSize(), tint = ZColor.Ink)
        }
        if (dot) Box(Modifier.align(Alignment.TopEnd).padding(10.dp).size(8.dp).clip(CircleShape).background(PayGold))
    }

@Composable private fun PrivacyLine() =
    Row(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(16.dp)) {
            Icon(PayLock.tone, null, Modifier.fillMaxSize(), tint = ZColor.Muted.copy(alpha = 0.2f)); Icon(PayLock.line, null, Modifier.fillMaxSize(), tint = ZColor.Muted)
        }
        Spacer(Modifier.width(8.dp))
        Text("Everything stays on this phone.", color = ZColor.Muted, fontSize = 13.sp)
    }

@Composable private fun EmptyPayments(smsOk: Boolean, onAdd: () -> Unit, onAllowSms: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 24.dp).clip(RoundedCornerShape(24.dp)).background(ZColor.Card).padding(16.dp, 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(40.dp)) {
            Icon(PhMore.Receipt.tone, null, Modifier.fillMaxSize(), tint = PayGold.copy(alpha = 0.3f))
            Icon(PhMore.Receipt.line, null, Modifier.fillMaxSize(), tint = ZColor.Ink)
        }
        Spacer(Modifier.height(16.dp))
        Text("Payments", color = ZColor.Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(if (smsOk) "They show up here as your SMS come in." else "Payments you add show here.", color = ZColor.Muted, fontSize = 15.sp)
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(16.dp)).background(ZColor.Ink).clickable(onClick = onAdd),
            contentAlignment = Alignment.Center) { Text("Add a payment", color = ZColor.Card, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
        if (!smsOk) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onAllowSms).padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center) {
                Text("Or let Zelu add them from bank SMS", color = ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)
            }
        }
    }
}
