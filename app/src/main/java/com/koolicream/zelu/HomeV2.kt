package com.koolicream.zelu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// The colours only Home's hero card, highlight tag and week chart use. The new themes set them; older themes fall back
// to their own ink and accent so Home still reads well in every theme.
internal class HomeLook(val hero: Brush, val onHero: Color, val heroBox: Color, val ring: Color, val ringTrack: Color,
                        val tag: Color, val onTag: Color, val barHi: Color, val bubble: Color, val onBubble: Color)

@Composable internal fun homeLook(): HomeLook {
    val name = PALETTES.getOrNull(ZTheme.palette)?.name; val d = ZTheme.dark
    fun c(v: Long) = Color(v)
    return when (name) {
        "Ink + Amber", "Ink + Lime", "Ink + Mint" -> {
            val hi = when (name) { "Ink + Lime" -> c(0xFFC3F36B); "Ink + Mint" -> if (d) c(0xFF5CC9A9) else c(0xFF3CAD8F); else -> c(0xFFFFC57A) }
            val onHi = when (name) { "Ink + Lime" -> c(0xFF24400A); "Ink + Mint" -> if (d) c(0xFF0B241D) else Color.White; else -> c(0xFF3A2500) }
            val tag = if (name == "Ink + Mint") (if (d) c(0xFF1E3D34) else c(0xFFD7F0E8)) else hi
            val onTag = if (name == "Ink + Mint") (if (d) c(0xFF7FE0C2) else c(0xFF14614D)) else onHi
            HomeLook(SolidColor(if (d) c(0xFF232325) else c(0xFF1A1718)), Color.White, Color.White.copy(alpha = if (d) 0.06f else 0.08f),
                hi, Color.White.copy(alpha = 0.15f), tag, onTag, if (d) hi else c(0xFF1C1E1D), hi, onHi)
        }
        "Midnight blue" -> HomeLook(
            Brush.linearGradient(if (d) listOf(c(0xFF1A1E4A), c(0xFF232C7A), c(0xFF3A4CB8)) else listOf(c(0xFF262858), c(0xFF1C2364), c(0xFF4A5ED0))),
            Color.White, Color.White.copy(alpha = 0.1f), if (d) c(0xFFC5F08A) else Color.White, Color.White.copy(alpha = 0.16f),
            c(0xFFC5F08A), c(0xFF1E3A0A), if (d) c(0xFF6E80F0) else c(0xFF1C2364), c(0xFFFC673A), Color.White)
        else -> HomeLook(SolidColor(ZColor.Ink), ZColor.Paper, ZColor.Paper.copy(alpha = 0.1f), ZColor.Accent, ZColor.Paper.copy(alpha = 0.18f),
            ZColor.OrangeSoft, ZColor.Ink, ZColor.Accent, ZColor.Accent, ZColor.AccentInk)
    }
}

// What Home shows, worked out once from the month's rows, bank balances and bills.
private class HomeNumbers(val spent: Double, val count: Int, val bank: Double?, val billsDue: Double, val safe: Double?,
                          val perDay: Double, val usedPct: Int, val payday: String, val onTrack: Boolean,
                          val week: List<Pair<String, Double>>, val bills: List<Reminder>, val recent: List<Row>)

private fun homeNumbers(rows: List<Row>, month: String, bankAccts: List<String>, balances: Map<String, Pair<Double, Long>>,
                        reminders: List<Reminder>, paid: Map<String, Boolean>, budget: Double): HomeNumbers {
    val (from, to) = MonthCycle.range(month)
    val today = Dates.today()
    val inMonth = rows.filter { it.date in from..to }
    val sum = Analytics.summarize(inMonth)
    val bal = bankAccts.mapNotNull { a -> balances[a]?.let { Analytics.estimateBalance(a, it, rows).balance } }
    val bank = if (bal.isEmpty()) null else bal.sum()
    val open = reminders.filter { !it.done && paid[it.id] != true }.sortedBy { it.dueDate }
    val due = open.filter { it.dueDate <= to }.sumOf { it.amount }
    val safe = when { bank != null -> bank - due; budget > 0 -> budget - sum.spent; else -> null }
    val left = if (today in from..to) Dates.daysBetween(today, to) + 1 else MonthCycle.length(month)
    val perDay = (safe ?: 0.0).coerceAtLeast(0.0) / left.coerceAtLeast(1)
    val used = if (safe == null) 0 else (sum.spent / (sum.spent + safe.coerceAtLeast(0.0)).coerceAtLeast(1.0) * 100).toInt().coerceIn(0, 100)
    val usual = Analytics.typicalDaily(rows, today)
    val names = listOf("M", "T", "W", "T", "F", "S", "S")
    val week = (6 downTo 0).map { back ->
        val d = Dates.shiftDays(today, -back)
        val wd = (Dates.parse(d).get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7
        names[wd] to rows.filter { it.date == d && it.kind == Kind.EXPENSE }.sumOf { it.amount }
    }
    val recent = rows.filter { it.kind == Kind.EXPENSE || it.kind == Kind.INCOME || it.kind == Kind.REFUND }.newestFirst().take(5)
    return HomeNumbers(sum.spent, inMonth.count { it.kind == Kind.EXPENSE }, bank, due, safe, perDay, used,
        dayMonth(Dates.shiftDays(to, 1)), usual <= 0 || perDay >= usual * 0.9, week, open.take(3), recent)
}

@Composable internal fun HomeV2(s: AppState, v: Filtered) = with(s) {
    val ctx = LocalContext.current
    val look = homeLook()
    val n = remember(rows, month, balances, reminders, reminderState, monthlyBudget, v.bankAccounts) {
        homeNumbers(rows, month, v.bankAccounts, balances, reminders, reminderState, monthlyBudget)
    }
    val still = noMotion()
    val enter = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { if (!still) enter.animateTo(1f, tween(600, easing = ZEaseOut)) }
    fun rise(i: Int) = Modifier.graphicsLayer {
        val t = ((enter.value * 1.4f) - i * 0.1f).coerceIn(0f, 1f); alpha = t; translationY = (1 - t) * 12.dp.toPx()
    }

    Column(Modifier.fillMaxWidth()) {
        // Month and settings
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable { rangeOpen = true }.padding(vertical = 8.dp, horizontal = 4.dp)
                .buttonLabel(stringResource(R.string.home_pick_month)), verticalAlignment = Alignment.CenterVertically) {
                Text(Dates.monthLong(month).substringBefore(' '), color = ZColor.Ink, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(6.dp)); ZGlyph("▾", color = ZColor.Muted, fontSize = 13.sp)
            }
            Spacer(Modifier.weight(1f))
            if (loading) { CheckingPill(); Spacer(Modifier.width(8.dp)) }
            TopIcon(stringResource(R.string.menu), onClick = { menuOpen = true }, dot = missedCount > missedSeen, dotLabel = "new messages to check") { MenuIcon() }
        }
        Spacer(Modifier.height(16.dp))
        if (smsOk) HeroWithSms(n, look, Modifier.then(rise(0))) else HeroNoSms(s, n, look, Modifier.then(rise(0)))

        if (!smsOk) {
            Spacer(Modifier.height(24.dp))
            Row(Modifier.then(rise(1)).fillMaxWidth().zCard(zRound(20.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).background(ZColor.Tile, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(20.dp)) {
                        val w = 1.8.dp.toPx(); val p = androidx.compose.ui.graphics.Path().apply {
                            moveTo(size.width * .17f, size.height * .2f); lineTo(size.width * .83f, size.height * .2f); lineTo(size.width * .83f, size.height * .67f)
                            lineTo(size.width * .37f, size.height * .67f); lineTo(size.width * .17f, size.height * .83f); close() }
                        drawPath(p, ZColor.Ink, style = Stroke(w))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_sms_title), color = ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.home_sms_sub), color = ZColor.Muted, fontSize = 13.sp)
                }
                Text(stringResource(R.string.home_allow), color = ZColor.Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(CircleShape).background(ZColor.Tile).border(1.dp, ZColor.Line, CircleShape).clickable {
                        try {
                            ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.fromParts("package", ctx.packageName, null)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                        } catch (e: Exception) { CrashLog.warn("HomeV2.allow", e) }
                    }.padding(horizontal = 14.dp, vertical = 10.dp))
            }
        }

        if (smsOk) {
            Spacer(Modifier.height(24.dp))
            Column(rise(1)) {
                SectionHead(stringResource(R.string.home_this_week), money(n.week.sumOf { it.second })) { view = Tab.SPEND }
                WeekBars(n.week, look)
            }
        }

        if (smsOk || n.bills.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            Column(rise(2)) {
                SectionHead(stringResource(R.string.home_next_bills), if (n.bills.isEmpty()) null else stringResource(R.string.home_see_all)) { view = Tab.DUES }
                if (n.bills.isEmpty()) EmptyLine(stringResource(R.string.home_bills_empty))
                else Column(Modifier.fillMaxWidth().zCard(zRound(20.dp))) {
                    val today = Dates.today()
                    n.bills.forEachIndexed { i, b ->
                        val days = Dates.daysBetween(today, b.dueDate)
                        val when_ = when { days < 0 -> stringResource(R.string.home_overdue); days == 0 -> stringResource(R.string.home_today); days == 1 -> stringResource(R.string.home_tomorrow)
                            else -> stringResource(R.string.home_in_days, days) }
                        HomeRow(b.counterparty?.takeIf { it.isNotBlank() } ?: b.account, b.account, money(b.amount), null,
                            tag = when_, tagHot = days <= 0, look = look, last = i == n.bills.lastIndex) { view = Tab.DUES }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Column(rise(3)) {
            SectionHead(stringResource(R.string.home_recent), if (n.recent.isEmpty()) null else stringResource(R.string.home_see_all)) { view = Tab.SPEND }
            if (n.recent.isEmpty()) EmptyLine(stringResource(R.string.home_recent_empty))
            else Column(Modifier.fillMaxWidth().zCard(zRound(20.dp))) {
                n.recent.forEachIndexed { i, r ->
                    val isIn = r.direction == Dir.CREDIT
                    HomeRow(r.counterparty?.takeIf { it.isNotBlank() } ?: catName(r.category),
                        catName(r.category) + ", " + prettyDate(r.date), (if (isIn) "+" else "−") + money(r.amount),
                        null, money = true, income = isIn, look = look, last = i == n.recent.lastIndex) { detailRow = r }
                }
            }
        }
    }
}

@Composable private fun HeroCard(look: HomeLook, modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(look.hero).padding(16.dp)) { content() }
}

@Composable private fun Tag(text: String, look: HomeLook) {
    Text(text, color = look.onTag, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
        modifier = Modifier.background(look.tag, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 4.dp))
}

// The big number counts up from 0 the first time it shows, and from the old value when it changes.
@Composable private fun BigAmount(value: Double, color: Color) {
    val still = noMotion()
    val shown = remember { Animatable(if (still) value.toFloat() else 0f) }
    LaunchedEffect(value) { if (still) shown.snapTo(value.toFloat()) else shown.animateTo(value.toFloat(), tween(700, easing = ZEaseOut)) }
    Row(verticalAlignment = Alignment.Top) {
        Text("₹", color = color.copy(alpha = 0.6f), fontSize = 20.sp, modifier = Modifier.padding(top = 6.dp, end = 2.dp))
        Text(groupIndian(Math.round(shown.value.toDouble()).coerceAtLeast(0)), color = color, fontSize = 44.sp, fontWeight = FontWeight.SemiBold,
            fontFamily = ZStyle.num, letterSpacing = (-1.5).sp, maxLines = 1)
    }
}

@Composable private fun HeroWithSms(n: HomeNumbers, look: HomeLook, modifier: Modifier) {
    HeroCard(look, modifier) {
        val safe = n.safe
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(if (safe != null) R.string.home_safe else R.string.home_spent_month), color = look.onHero.copy(alpha = 0.9f), fontSize = 14.sp, modifier = Modifier.weight(1f))
            if (safe != null) Tag(stringResource(if (n.onTrack) R.string.home_on_track else R.string.home_go_slow), look)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BigAmount(safe?.coerceAtLeast(0.0) ?: n.spent, look.onHero)
                Text(if (safe != null) stringResource(R.string.home_per_day, money(n.perDay), n.payday) else stringResource(R.string.home_payments_n, n.count),
                    color = look.onHero.copy(alpha = 0.7f), fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
            }
            if (safe != null) Ring(n.usedPct, look)
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniBox(stringResource(R.string.home_in_bank), n.bank?.let { money(it) } ?: "—", look, Modifier.weight(1f))
            MiniBox(stringResource(R.string.home_bills_due), money(n.billsDue), look, Modifier.weight(1f))
            MiniBox(stringResource(R.string.home_spent), money(n.spent), look, Modifier.weight(1f))
        }
    }
}

@Composable private fun Ring(pct: Int, look: HomeLook) {
    val still = noMotion()
    val fill = remember { Animatable(if (still) pct / 100f else 0f) }
    LaunchedEffect(pct) { if (still) fill.snapTo(pct / 100f) else fill.animateTo(pct / 100f, tween(800, delayMillis = 150, easing = ZEaseOut)) }
    Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(72.dp)) {
            val w = 7.dp.toPx(); val inset = w / 2
            val sz = Size(size.width - w, size.height - w)
            drawArc(look.ringTrack, 0f, 360f, false, Offset(inset, inset), sz, style = Stroke(w))
            drawArc(look.ring, -90f, 360f * fill.value, false, Offset(inset, inset), sz, style = Stroke(w, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$pct%", color = look.onHero, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.home_used), color = look.onHero.copy(alpha = 0.7f), fontSize = 10.sp)
        }
    }
}

@Composable private fun MiniBox(label: String, value: String, look: HomeLook, modifier: Modifier) {
    Column(modifier.background(look.heroBox, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 8.dp)) {
        Text(label, color = look.onHero.copy(alpha = 0.7f), fontSize = 12.sp, maxLines = 1)
        Text(value, color = look.onHero, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = ZStyle.num, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// Without SMS access: the month's total and a box to type a payment like "chai 20".
@Composable private fun HeroNoSms(s: AppState, n: HomeNumbers, look: HomeLook, modifier: Modifier) = with(s) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    val parsed = remember(text) { QuickAdd.parse(text) }
    val cash = stringResource(R.string.cash_label)
    fun save() {
        val p = parsed ?: return
        text = ""
        scope.launch {
            withContext(Dispatchers.IO) {
                val id = "cash-" + java.util.UUID.randomUUID().toString().take(12)
                val day = Dates.today(); val ms = System.currentTimeMillis()
                val note = ctx.getString(R.string.added_by_you_note)
                val own = Storage.splitList(Storage.loadSettings(ctx).ownAccounts)
                val cat = p.category ?: Classifier.classify(Txn(id, day, paiseOf(p.amount), Dir.DEBIT, p.name, null, note, "manual", cash, ms), own).category
                Storage.addManualTxn(ctx, Row(id, day, paiseOf(p.amount), Dir.DEBIT, p.name, null, note, "manual", cash, Kind.EXPENSE, cat, ms), null)
            }
            reload()
        }
    }
    HeroCard(look, modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.home_spent_month), color = look.onHero.copy(alpha = 0.9f), fontSize = 14.sp, modifier = Modifier.weight(1f))
            if (n.count > 0) Tag(stringResource(R.string.home_payments_n, n.count), look)
        }
        Spacer(Modifier.height(8.dp))
        BigAmount(n.spent, look.onHero)
        Text(stringResource(R.string.home_type_hint), color = look.onHero.copy(alpha = 0.7f), fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().height(52.dp).background(look.heroBox, CircleShape).padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                if (text.isEmpty()) Text(stringResource(R.string.home_type_placeholder), color = look.onHero.copy(alpha = 0.6f), fontSize = 15.sp)
                BasicTextField(text, { text = it.take(40) }, singleLine = true, cursorBrush = SolidColor(look.onHero),
                    textStyle = TextStyle(color = look.onHero, fontSize = 15.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { save() }),
                    modifier = Modifier.fillMaxWidth().buttonLabel(stringResource(R.string.home_type_label)))
            }
            val on = parsed != null
            val a by animateFloatAsState(if (on) 1f else 0.4f, tween(150), label = "add")
            Text(stringResource(R.string.home_add), color = look.onTag, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.graphicsLayer { alpha = a }.clip(CircleShape).background(look.tag)
                    .clickable(enabled = on) { save() }.padding(horizontal = 16.dp, vertical = 10.dp))
        }
        // What Zelu understood, before you add it.
        Row(Modifier.padding(top = 8.dp).heightIn(min = 26.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            parsed?.let { p ->
                listOf(money(p.amount), p.category?.let { catName(it) } ?: stringResource(R.string.home_auto_cat), cash, stringResource(R.string.home_today)).forEach {
                    Text(it, color = look.onHero, fontSize = 12.sp, modifier = Modifier.background(look.heroBox, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }
        }
    }
}

// "chai 20", "auto 400", "20 milk": an amount and a name; a few common words map straight to a category.
internal object QuickAdd {
    class Parsed(val amount: Double, val name: String, val category: String?)
    private val CATS = mapOf("chai" to "Food", "tea" to "Food", "coffee" to "Food", "lunch" to "Food", "dinner" to "Food", "breakfast" to "Food",
        "snacks" to "Food", "auto" to "Travel", "cab" to "Travel", "uber" to "Travel", "ola" to "Travel", "bus" to "Travel", "metro" to "Travel",
        "petrol" to "Fuel", "diesel" to "Fuel", "milk" to "Groceries", "vegetables" to "Groceries", "fruits" to "Groceries")
    fun parse(s: String): Parsed? {
        val m = Regex("""(\d+(?:\.\d{1,2})?)""").find(s) ?: return null
        val amt = m.value.toDoubleOrNull()?.takeIf { it > 0 && it < 10_000_000 } ?: return null
        val words = s.removeRange(m.range).trim().replace(Regex("\\s+"), " ")
        val name = words.ifBlank { "Payment" }.replaceFirstChar { it.uppercase() }
        return Parsed(amt, name, CATS[words.lowercase().substringBefore(' ')])
    }
}

@Composable private fun SectionHead(title: String, link: String?, onLink: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = ZColor.Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (link != null) Text(link, color = ZColor.Muted, fontSize = 13.sp, fontFamily = ZStyle.num,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onLink() }.padding(horizontal = 4.dp, vertical = 4.dp))
    }
}

@Composable private fun EmptyLine(text: String) {
    Text(text, color = ZColor.Muted, fontSize = 14.sp, modifier = Modifier.fillMaxWidth().zCard(zRound(20.dp)).padding(16.dp))
}

// Seven days, today last. Tap a day to see its total in the bubble.
@Composable private fun WeekBars(week: List<Pair<String, Double>>, look: HomeLook) {
    var sel by remember(week) { mutableIntStateOf(week.indices.maxByOrNull { week[it].second } ?: 6) }
    val still = noMotion()
    val grow = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { if (!still) grow.animateTo(1f, tween(500, easing = ZEaseOut)) }
    val mx = week.maxOf { it.second }.coerceAtLeast(1.0)
    Column(Modifier.fillMaxWidth().zCard(zRound(20.dp)).padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)) {
        Box(Modifier.fillMaxWidth().height(24.dp)) {
            Row(Modifier.fillMaxWidth()) {
                week.indices.forEach { i ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (i == sel) Text(money(week[i].second), color = look.onBubble, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = ZStyle.num,
                            maxLines = 1, softWrap = false, modifier = Modifier.background(look.bubble, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(100.dp).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            week.forEachIndexed { i, (_, v) ->
                val frac = (v / mx).toFloat().coerceAtLeast(0.04f) * grow.value
                Box(Modifier.weight(1f).fillMaxHeight(frac.coerceAtLeast(0.01f)).clip(RoundedCornerShape(8.dp))
                    .background(if (i == sel) look.barHi else ZColor.Tile).clickable { sel = i }.buttonLabel(week[i].first + " " + money(v)))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            week.forEachIndexed { i, (d, _) ->
                Text(d, color = if (i == sel) ZColor.Ink else ZColor.Muted, fontSize = 11.sp, fontWeight = if (i == sel) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

@Composable private fun HomeRow(name: String, sub: String, amount: String, amountSub: String?, tag: String? = null, tagHot: Boolean = false,
                                money: Boolean = false, income: Boolean = false, look: HomeLook, last: Boolean, onClick: () -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(ZColor.Tile, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Text(name.trim().take(1).uppercase(), color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (tag != null) {
                        Spacer(Modifier.width(6.dp))
                        Text(tag, color = if (tagHot) look.onTag else ZColor.Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                            modifier = Modifier.background(if (tagHot) look.tag else ZColor.Tile, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                }
                Text(sub, color = ZColor.Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Text(amount, color = if (income) ZColor.Income else ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = ZStyle.num, maxLines = 1)
        }
        if (!last) Box(Modifier.fillMaxWidth().padding(start = 66.dp).height(1.dp).background(ZColor.Line))
    }
}
