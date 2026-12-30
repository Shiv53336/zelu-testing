package com.koolicream.zelu

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.graphics.compositeOver
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.drawBehind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Revamp Insights page, from the approved mock: period picker, events, summary, calendar, where it went (bubbles),
// your story, month by month. Everything follows the one shared period (AppState.period / AppState.month).
// Drop it into the page's scrolling column: InsightsPage(s).

// The design's red for more and green for less, light and dark.
private val Up get() = if (ZTheme.dark) Color(0xFFFF7A7A) else Color(0xFFD93C3C)
private val DownC get() = if (ZTheme.dark) Color(0xFF5BC48A) else Color(0xFF1E7A46)
// A white card's soft shadow, as in the design (none in dark, where cards sit on black).
private fun Modifier.cardShadow(r: Dp) = if (ZTheme.dark) this else this.shadow(6.dp, RoundedCornerShape(r), ambientColor = Color(0x10000000), spotColor = Color(0x14000000))

// Big amounts: tight letters and even digits, as in the design.
private val BigNum = androidx.compose.ui.text.TextStyle(letterSpacing = (-0.03f).em, lineHeight = 1.15f.em, fontFeatureSettings = "tnum")

/** The page behind Insights in the design. */
internal val InsPage get() = if (ZTheme.dark) ZColor.Paper else Color(0xFFF2F2F4)

private fun calDate(d: String) = CalDate(d.take(4).toInt(), d.substring(5, 7).toInt() - 1, d.substring(8, 10).toInt())
private fun ymd(c: CalDate) = "%04d-%02d-%02d".format(c.y, c.m + 1, c.d)
private fun catIcon(c: String) = PhMore.forCategory(c) ?: PhMore.Question
private fun dayLabel(d: String) = "${d.substring(8).toInt()} ${Period.short(d)}"

private const val STORY_MIN = 15

// A bill counts as paid when a payment to the same payee for about the same amount sits near its due date,
// so the day pop-up never says 'Overdue' over the payment that settled it.
internal fun paidByRow(r: Reminder, rows: List<Row>): Boolean {
    val who = (r.counterparty ?: "").lowercase().split(Regex("[^a-z0-9]+")).firstOrNull { it.length >= 3 } ?: return false
    return rows.any { t -> t.direction == Dir.DEBIT && kotlin.math.abs(t.amount - r.amount) <= maxOf(1.0, r.amount * 0.02) &&
        Dates.daysBetween(r.dueDate, t.date) in -10..10 && (t.counterparty ?: t.account).lowercase().contains(who) }
}

@Composable internal fun InsightsPage(s: AppState, onAddPayment: () -> Unit = { s.addNew = true }) {
    val p = if (Period.isRange(s.period)) s.period else "month"
    val months = Period.months(p, s.month)
    // A year that so far holds one month is just that month, never "Jan – Jan".
    val name = if (months.size == 1) Dates.monthLong(months.first()) else Period.name(p, s.month)
    val rows = remember(s.rows, s.excludeEmi) { spendRowsOf(s) }
    val from = MonthCycle.range(months.first()).first
    val to = MonthCycle.range(months.last()).second
    val inPeriod = remember(rows, from, to) { rows.filter { it.date in from..to } }
    val totals = remember(rows, months) { months.associateWith { monthSpend(rows, it) } }
    val total = totals.values.sum()
    // Without SMS, Insights waits for enough payments to say something real.
    val count = remember(s.rows, from, to) { s.rows.count { it.kind == Kind.EXPENSE && it.date in from..to } }
    // With SMS on and nothing yet, the friendly start card too, never charts of nothing.
    val few = (!s.smsOk && count < STORY_MIN) || count == 0
    val label = if (p == "month") Period.short(s.month) else name

    // The design's own gaps: 30 under the events, 14 from the total to the calendar, 8 above each title.
    Column {
        PeriodPicker(s)
        Spacer(Modifier.height(2.dp))
        EventsStrip(s, inPeriod, from, to, name, emptyText = if (few) "Trips and events show up here once you tag a payment with one." else null)
        Spacer(Modifier.height(30.dp))
        if (few) Text(buildAnnotatedString {
            if (count == 0) append("Nothing added in ${if (p == "month") Dates.monthLong(s.month) else name} yet")
            else {
                withStyle(SpanStyle(color = ZColor.Ink, fontWeight = FontWeight.SemiBold)) { append(money(total)) }
                append(" added in $label · " + plural(count, "payment", "payments"))
            }
        }, color = RevMuted, fontSize = 14.sp)
        else SummaryLine(rows, p, s.month, total, months.size, label)
        Spacer(Modifier.height(14.dp))
        if (p == "month") MonthCalendar(s, rows, blank = few && count == 0, from = from, to = to) else RangeCalendar(s, rows, months, totals)
        if (few) {
            Spacer(Modifier.height(16.dp))
            StartCard(s, count, p == "month" && s.month == Dates.todayMonth(), onAddPayment)
        } else {
            Section("Where it went") { Bubbles(s, inPeriod, months.size) }
            Section("Your $name story") { Story(s, rows, inPeriod, p, months, totals) }
            Section("Month by month") { MonthByMonth(s, rows, p) }
        }
    }
}

// The start card, as in the design: 24 corners, 20 padding, a 17 bold title. The SMS ask sits inside it (one request on the
// page, not two), and the big Add button shows only before the first payment.
@Composable private fun StartCard(s: AppState, count: Int, thisMonth: Boolean, onAdd: () -> Unit) =
    Column(Modifier.fillMaxWidth().cardShadow(24.dp).clip(RoundedCornerShape(24.dp)).background(ZColor.Card).padding(20.dp)) {
    val more = STORY_MIN - count
    Text(if (count == 0) "Insights start with your payments" else "Your story needs a few more payments", color = ZColor.Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(4.dp))
    Text(if (count == 0) "Add $STORY_MIN payments and Zelu shows where your money went, your month story and how months compare."
        else "Add $more more${if (thisMonth) " this month" else ""} and Zelu shows where your money went and how it compares.", color = RevMuted, fontSize = 14.sp)
    if (count > 0) {
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(ZColor.Line)) {
            Box(Modifier.fillMaxWidth(count / STORY_MIN.toFloat()).fillMaxHeight().clip(CircleShape).background(InGold))
        }
        Text("$count of $STORY_MIN payments", color = RevMuted, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
    } else {
        Spacer(Modifier.height(16.dp))
        // The page's text colour as the button: near-black in light, near-white in dark, so it never melts into the card.
        Box(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(16.dp)).background(ZColor.Ink)
            .clickable(role = Role.Button) { onAdd() }, contentAlignment = Alignment.Center) {
            Text("Add a payment", color = ZColor.Paper, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
    if (!s.smsOk) {
        val askSms = rememberSmsAsk(s)
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(ZColor.Line))
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF2F7FD8).copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                InkDuo(DIc.ChatText, 22.dp, Color(0xFF2F7FD8))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Get the full picture", color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("Allow SMS reading and Zelu adds every bank payment for you.", color = RevMuted, fontSize = 14.sp)
            }
            Spacer(Modifier.width(12.dp))
            Text("Allow", color = ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(16.dp))
                .background(ZColor.Tile).clickable(role = Role.Button, onClick = askSms).heightIn(min = 48.dp).wrapContentHeight().padding(horizontal = 16.dp))
        }
        if (count > 0) Text("Add a payment", color = ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
            modifier = Modifier.padding(top = 8.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button) { onAdd() }.heightIn(min = 48.dp).wrapContentHeight())
    } else if (count > 0) {
        Text("Add a payment", color = ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
            modifier = Modifier.padding(top = 8.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button) { onAdd() }.heightIn(min = 48.dp).wrapContentHeight())
    }
}

@Composable private fun Section(title: String, content: @Composable () -> Unit) = Column(Modifier.padding(top = 8.dp)) {
    Text(title, color = ZColor.Ink, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
    content()
}

@Composable private fun CardBox(mod: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(mod.fillMaxWidth().cardShadow(24.dp).clip(RoundedCornerShape(24.dp)).background(ZColor.Card).padding(16.dp), content = content)

// ---- Events in {period} ----
// From the design: cards tinted with the event's own colour and icon (the same as All events), 72% of the row wide,
// running to the screen's edges and settling on a card; the group goes top right and the name drops it.
@Composable private fun EventsStrip(s: AppState, inPeriod: List<Row>, from: String, to: String, name: String, emptyText: String? = null) {
    val today = Dates.today()
    val events = remember(inPeriod, Events.byId) {
        inPeriod.mapNotNull { r -> Events.of(r)?.let { it to r } }.groupBy({ it.first }, { it.second }).map { (ev, rs) ->
            val all = s.rows.filter { Events.of(it) == ev }
            // Ongoing only while it still runs: a payment after this period and one in the last two weeks.
            val ongoing = all.any { it.date > to } && all.maxOf { it.date } >= Dates.shiftDays(today, -14)
            listOf(ev, rs, Analytics.summarize(rs).spent, rs.count { it.kind == Kind.EXPENSE }, ongoing)
        }.sortedByDescending { it[2] as Double }
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Events in $name", color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (Events.byId.isNotEmpty()) Text("All events", color = RevMuted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button) { s.eventsOpen = true }.heightIn(min = 48.dp).wrapContentHeight().padding(start = 8.dp))
        }
        if (events.isEmpty()) Text(emptyText ?: "No events in $name", color = RevMuted, fontSize = 14.sp,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ZColor.Card).padding(16.dp))
        else BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cardW = maxWidth * 0.72f
            val list = rememberLazyListState()
            // Wider than the page by its 16 margins on each side, so cards slide to the screen's edge.
            LazyRow(Modifier.layout { m, c ->
                    val extra = 16.dp.roundToPx()
                    val pl = m.measure(c.copy(minWidth = c.maxWidth + 2 * extra, maxWidth = c.maxWidth + 2 * extra))
                    layout(c.maxWidth, pl.height) { pl.place(-extra, 0) }
                }, state = list, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                flingBehavior = androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior(list)) {
                items(events, key = { it[0] as String }) { e ->
                    val ev = e[0] as String; val n = e[3] as Int
                    val (_, tint) = eventLook(ev)
                    val group = eventGroupOf(ev)
                    val short = if (group != null) ev.substring(ev.indexOf(group) + group.length).trimStart(' ', '–', '—', ':', '-').ifBlank { ev } else ev
                    Column(Modifier.width(cardW).cardShadow(24.dp).clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(tint.copy(alpha = 0.18f).compositeOverCard(), tint.copy(alpha = 0.07f).compositeOverCard())))
                        .border(1.dp, tint.copy(alpha = 0.22f), RoundedCornerShape(24.dp))
                        .clickable { s.open(Page.Event(ev)) }.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(ZColor.Card.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) { InkDuo(eventPh(ev), 24.dp, tint) }
                            Spacer(Modifier.width(8.dp))
                            Spacer(Modifier.weight(1f))
                            // The group as a pill in the event's own colour, as in the design.
                            Text(group ?: "Event", color = if (ZTheme.dark) lerp(Color.White, tint, 0.55f) else lerp(ZColor.Ink, tint, 0.70f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.14f).compositeOverCard().copy(alpha = 0.7f)).padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(short, color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        FitText(money(e[2] as Double), ZColor.Ink, 28.sp, fontWeight = FontWeight.SemiBold, minScale = 0.5f, style = BigNum)
                        Text(plural(n, "payment", "payments") + if (e[4] as Boolean) " · ongoing" else "", color = RevMuted, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// ---- ₹X in Dec · ▼ ₹Y vs Nov ----
@Composable private fun SummaryLine(rows: List<Row>, p: String, month: String, total: Double, n: Int, name: String) {
    val text = buildAnnotatedString {
        withStyle(SpanStyle(color = ZColor.Ink, fontWeight = FontWeight.SemiBold)) { append(money(total)) }
        append(" in $name")
        if (p != "month") { append(" · ${money(total / n)} a month"); return@buildAnnotatedString }
        val prev = Dates.shiftMonth(month, -1)
        // While the month runs, compare with the same days of last month.
        val cut = if (month == Dates.todayMonth()) MonthCycle.dayIndex(month, Dates.today()) else 99
        val pr = MonthCycle.range(prev).let { (a, b) -> Analytics.summarize(rows.filter { it.date in a..b && MonthCycle.dayIndex(prev, it.date) <= cut }).spent }
        if (pr <= 0) return@buildAnnotatedString
        val d = total - pr
        append(" · ")
        if (kotlin.math.abs(d) < 1) { append("same as ${Period.short(prev)}"); return@buildAnnotatedString }
        withStyle(SpanStyle(color = if (d > 0) Up else DownC, fontWeight = FontWeight.SemiBold)) { append((if (d > 0) "▲ " else "▼ ") + money(kotlin.math.abs(d))) }
        append(" vs ${Period.short(prev)}")
    }
    Text(text, color = RevMuted, fontSize = 14.sp)
}

// ---- The calendar's marks: bills due, bills paid and subscriptions paid, in every month ----
/** [rowIds] are the payments already shown as a bill, [reminderOf] the reminder behind a mark (none for a plain payment). */
internal class CalMarks(val byMonth: Map<String, List<CalBill>>, val rowIds: Set<String>, val reminderOf: Map<Long, String>)

private val REPEAT_LOOK by lazy { PhMore.ArrowsClockwise to Color(0xFFF08A24) }
private val NO_MARKS = CalMarks(emptyMap(), emptySet(), emptyMap())
private object CalMarksCache { @Volatile var last: Pair<List<Any>, CalMarks>? = null }

private val BILL_CATS = setOf("Subscriptions", "Bills", "Insurance", "Rent", "Internet", "Mobile")
// Never a mark, however regular: everyday spending, and loan EMIs, which the design keeps apart from bills.
private val NOT_BILLS = setOf("Food", "Groceries", "Milk & Dairy", "Shopping", "Fuel", "Travel", "FASTag", "Personal care", "ATM / Cash", "Health",
    "Entertainment", "Transfer", "Gift", "Donation", "Wallet", "Card bill", "Bank charges", "EMI", "Investment")
private val STREAMING = Regex("""\b(netflix|hotstar|jiohotstar|prime ?video|sony ?liv|zee5|spotify|youtube|gaana|wynk|audible|kuku|jiosaavn|hungama|mx ?player|voot|eros now|alt ?balaji)\b""", RegexOption.IGNORE_CASE)

private fun billWord(n: String?) = (n ?: "").lowercase().split(Regex("[^a-z0-9]+")).firstOrNull { it.length >= 3 }
private fun sameSize(a: Double, b: Double, by: Double) = kotlin.math.abs(a - b) <= maxOf(1.0, b * by)

/** Payments to one payee once a month, on about the same day for about the same amount, in 3 of any 4 months running. */
private fun repeatingRows(rows: List<Row>): Set<String> {
    val out = HashSet<String>()
    rows.filter { it.kind == Kind.EXPENSE && it.direction == Dir.DEBIT && it.category !in NOT_BILLS && it.category !in BILL_CATS && !it.counterparty.isNullOrBlank() }
        .groupBy { it.counterparty!!.trim().lowercase() }.values.forEach { rs ->
            val once = rs.groupBy { it.date.take(7) }.values.mapNotNull { it.singleOrNull() }.map { r ->
                Triple(r, r.date.take(4).toInt() * 12 + r.date.substring(5, 7).toInt(), r.date.substring(8, 10).toInt()) }
            if (once.size >= 3) once.forEach { (r, m, d) ->
                if (once.count { (o, om, od) -> kotlin.math.abs(om - m) <= 3 && sameSize(o.amount, r.amount, 0.15) &&
                        kotlin.math.abs(od - d).let { minOf(it, 30 - it) } <= 5 } >= 3) out += r.id
            }
        }
    return out
}

internal fun calMarks(dues: List<Reminder>, state: Map<String, Boolean>, rows: List<Row>): CalMarks {
    val auto = autoSettledReminders(dues, rows)
    val byDate = rows.filter { it.kind == Kind.EXPENSE || it.kind == Kind.TRANSFER || it.kind == Kind.INVEST }.groupBy { it.date }
    val catOf = HashMap<String, String>()
    rows.forEach { r -> r.counterparty?.let { catOf.putIfAbsent(it.lowercase(), r.category) } }
    fun streaming(n: String?) = n != null && STREAMING.containsMatchIn(n)
    val used = HashSet<String>(); val out = ArrayList<CalBill>(); val ids = HashMap<Long, String>(); val seen = ArrayList<Reminder>()
    dues.sortedBy { it.dueDate }.forEach { r ->
        if (r.source == "loan") return@forEach
        if (r.source == "repeat" && catOf[r.counterparty?.lowercase()] in NOT_BILLS && !streaming(r.counterparty)) return@forEach
        val w = billWord(r.counterparty)
        // One bill told twice (a statement, then a reminder of it) is one mark.
        if (w != null && seen.any { billWord(it.counterparty) == w && it.account == r.account && kotlin.math.abs(it.amount - r.amount) < 1 && Dates.daysBetween(it.dueDate, r.dueDate) in 0..5 }) return@forEach
        seen += r
        val mine = state[r.id]
        val near = if (mine == false) emptyList() else (-25..10).flatMap { byDate[Dates.shiftDays(r.dueDate, it)].orEmpty() }.filter { it.id !in used }
        fun gap(t: Row) = Dates.daysBetween(r.dueDate, t.date).let { kotlin.math.abs(it) }
        fun named(t: Row, by: Double) = w != null && t.direction == Dir.DEBIT && gap(t) <= 10 && (t.counterparty ?: t.account).lowercase().contains(w) &&
            (r.amount <= 0 || sameSize(t.amount, r.amount, by))
        val settled = mine ?: (r.done || r.id in auto)
        // The payment that paid it: the same payee and amount, else the one the app matched; a bill known to be paid may differ more.
        val row = (if (Reconcile.isCardBill(r)) near.firstOrNull { it.category == "Card bill" && it.account == r.account && kotlin.math.abs(it.amount - r.amount) < 1 }
            else near.filter { named(it, 0.02) }.minByOrNull(::gap))
            ?: Reconcile.paidBy(r, near) ?: if (settled) near.filter { named(it, 0.25) }.minByOrNull(::gap) else null
        if (row != null) used += row.id
        val id = r.id.hashCode().toLong(); ids[id] = r.id
        val (icon, tint) = billLook(r).let { if (it.first === PhMore.Receipt && (r.source == "repeat" || r.source == "plan")) REPEAT_LOOK else it }
        // A paid bill sits on the day it was paid, an open one on the day it is due.
        out += CalBill(id, calDate(row?.date ?: r.dueDate), if (r.counterparty.isNullOrBlank() && r.account.isNotBlank()) accountLabel(r.account) else dueName(r), if (r.recurring) "Bills" else "Other", row?.amount ?: r.amount,
            settled || row != null, billBankLogo(r), icon, tint)
    }
    // Every other bill or subscription payment, on the day it was paid. It has no reminder, so it is only ever "Paid".
    val repeats = repeatingRows(rows)
    val looks = HashMap<String, Pair<PhIcon, Color>>()   // an icon is worked out once per name, not per payment
    rows.forEach { t ->
        if (t.id in used || t.kind != Kind.EXPENSE || t.direction != Dir.DEBIT) return@forEach
        val name = t.counterparty ?: t.account
        if (t.category !in BILL_CATS && t.id !in repeats && !(t.category == "Entertainment" && streaming(name))) return@forEach
        used += t.id
        val (icon, tint) = looks.getOrPut(t.category + "|" + name) {
            val named = if (t.category == "Subscriptions") null else billLook(Reminder("", t.date, t.amount, null, name, "", false, "", ""))
            if (named != null && named.first !== PhMore.Receipt) named else PhMore.forCategory(t.category)?.let { it to catColor(t.category) } ?: REPEAT_LOOK
        }
        out += CalBill((1L shl 40) + t.id.hashCode(), calDate(t.date), niceName(name), t.category, t.amount, true, null, icon, tint)
    }
    fun hasLogo(b: CalBill) = b.logo != null || payLogoFor(b.name) != null || BrandLogos.forName(b.name) != null
    // The day shows its first mark: a logo before an icon, then the bigger bill.
    return CalMarks(out.sortedWith(compareBy<CalBill> { it.date.d }.thenByDescending { hasLogo(it) }.thenByDescending { it.amount })
        .groupBy { "%04d-%02d".format(it.date.y, it.date.m + 1) }, used, ids)
}

// ---- Calendar: one month with bills, or a grid of mini months ----
@Composable private fun MonthCalendar(s: AppState, rows: List<Row>, blank: Boolean = false, from: String = "", to: String = "~") {
    // The calendar counts the same days as the total above it: with a payday month, days outside it stay empty.
    val byDay = remember(rows, from, to) { rows.filter { it.date in from..to }.groupBy { it.date } }
    val spent = remember(byDay) { byDay.mapValues { Analytics.summarize(it.value).spent } }
    if (from.take(7) != to.take(7)) Text("Your month runs ${dayLabel(from)} – ${dayLabel(to)}", color = RevMuted, fontSize = 13.sp)
    // Every month's marks at once: turning the page only looks them up.
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val today = Dates.today()
    // Worked out off the screen's thread. The last result shows at once on the next visit, while it is checked again.
    val key = listOf(s.reminders, s.reminderState, s.rows).map { System.identityHashCode(it) } + today
    val known by produceState(CalMarksCache.last?.takeIf { it.first == key }?.second, key) {
        val fresh = withContext(Dispatchers.Default) { calMarks(scheduledDues(ctx, s.reminders, s.rows, today), s.reminderState, s.rows) }
        CalMarksCache.last = key to fresh; value = fresh
    }
    val marks = known ?: NO_MARKS
    val y = s.month.take(4).toInt(); val m = s.month.substring(5, 7).toInt() - 1
    SpendCalendarScreen(
        today = calDate(today),
        spendOn = { c -> spent[ymd(c)] ?: 0.0 },
        paymentsOn = { c -> byDay[ymd(c)].orEmpty().filter { it.kind == Kind.EXPENSE && it.id !in marks.rowIds }.map { CalPay(niceName(it.counterparty ?: it.account), it.category, it.amount) } },
        billsIn = { yy, mm -> marks.byMonth["%04d-%02d".format(yy, mm + 1)].orEmpty() },
        onMarkPaid = { b -> marks.reminderOf[b.id]?.let { s.markReminder(it, true) } },
        month = y to m,
        onMonth = { yy, mm -> s.month = "%04d-%02d".format(yy, mm + 1); s.daySel = 0 },
        embedded = true,
        blank = blank,
        billsKnown = known != null,
    )
}

@Composable private fun RangeCalendar(s: AppState, rows: List<Row>, months: List<String>, totals: Map<String, Double>) {
    val days = remember(rows, months) { months.associateWith { m -> (1..Dates.daysInMonth(m)).map { d -> rows.filter { it.date == "$m-%02d".format(d) }.let { Analytics.summarize(it).spent } } } }
    val max = days.values.flatten().maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
    val today = Dates.today()
    // 8 between the small months both ways, and each row's cards end at one height.
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { months.chunked(3).forEach { line ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            line.forEach { m ->
                Column(Modifier.weight(1f).fillMaxHeight().cardShadow(16.dp).clip(RoundedCornerShape(16.dp)).background(ZColor.Card)
                    .clickable { s.period = "month"; s.month = m; s.daySel = 0 }.padding(12.dp)
                    .semantics { contentDescription = Dates.monthLong(m) + ", " + money(totals[m] ?: 0.0) }) {
                    Text(Period.short(m), color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(money(totals[m] ?: 0.0), color = RevMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    val lead = calDate("$m-01").let { java.util.Calendar.getInstance().run { clear(); set(it.y, it.m, 1); (get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7 } }
                    val cells = List(lead) { -1.0 } + days.getValue(m).mapIndexed { i, v -> if ("$m-%02d".format(i + 1) > today) -2.0 else v }
                    cells.chunked(7).forEach { wk ->
                        Row(Modifier.padding(bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            (0 until 7).forEach { i ->
                                val v = wk.getOrNull(i) ?: -1.0
                                val r = v / max
                                // Days to come are only an outline; quiet days stay quiet (14, 30, 55 and 100%).
                                val c = when {
                                    v == -1.0 || v == -2.0 -> Color.Transparent
                                    v <= 0 -> ZColor.Line.copy(alpha = 0.8f)
                                    else -> RevInk.copy(alpha = if (r > 0.6) 1f else if (r > 0.25) 0.55f else if (r > 0.08) 0.30f else 0.14f)
                                }
                                Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(2.dp)).background(c)
                                    .then(if (v == -2.0) Modifier.border(1.dp, ZColor.Line, RoundedCornerShape(2.dp)) else Modifier))
                            }
                        }
                    }
                }
            }
            repeat(3 - line.size) { Spacer(Modifier.weight(1f)) }
        }
    } }
}

// ---- Where it went: category bubbles, ring = spent of the category's budget ----
private val SPOTS = listOf(Triple(172, 120, 56), Triple(62, 160, 50), Triple(285, 95, 46), Triple(288, 200, 36), Triple(60, 52, 36), Triple(165, 32, 28), Triple(175, 222, 26))

// The design's own pale tints; any other category gets the neutral one with a breath of its colour.
private fun bubbleTint(c: String): Color {
    val d = ZTheme.dark
    fun of(l: Long, k: Long) = Color(if (d) k else l)
    return when (c) {
        "Shopping" -> of(0xFFE7ECF2, 0xFF1E252D)
        "Food" -> of(0xFFF4ECE2, 0xFF2B241C)
        "Groceries", "Milk & Dairy" -> of(0xFFE6EFE9, 0xFF202020)
        "Travel", "Fuel", "FASTag" -> of(0xFFE9ECEF, 0xFF20252A)
        "Entertainment", "Subscriptions" -> of(0xFFF3E8E8, 0xFF2B1F20)
        "Health", "Fitness", "Gym" -> of(0xFFF1E8EC, 0xFF2A1F24)
        "Unknown", "Uncategorised", "Other", "" -> of(0xFFF2EFE8, 0xFF27251F)
        else -> lerp(of(0xFFF2EFE8, 0xFF27251F), catColor(c), if (d) 0.10f else 0.07f)
    }
}

@Composable private fun Bubbles(s: AppState, inPeriod: List<Row>, n: Int) {
    val all = remember(inPeriod) { Analytics.byCategory(inPeriod) }
    val cats = all.take(SPOTS.size)
    if (cats.isEmpty()) { Text("No spending yet", color = RevMuted, fontSize = 14.sp); return }
    val pop = remember(cats) { Animatable(0f) }
    LaunchedEffect(cats) { pop.animateTo(1f, tween(600, easing = ZEaseOut)) }
    // How much of the month has gone, so a limit used faster than that turns amber before it's passed.
    val elapsed = remember(s.month) { if (s.month == Dates.todayMonth()) MonthCycle.range(s.month).let { (a, b) ->
        (Dates.daysBetween(a, Dates.today()) + 1f) / (Dates.daysBetween(a, b) + 1f) } else 1f }
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(340f / 250f)) {
        val k = maxWidth / 340f
        val dark = ZTheme.dark
        val grey = if (dark) Color(0xFF9A9A9A) else Color(0xFF6B6B6B)
        cats.forEachIndexed { i, (c, v) ->
            val (cx, cy, r) = SPOTS[i]
            val limit = (s.budgets[c] ?: 0.0) * n
            val frac = if (limit > 0) (v / limit).toFloat() else 0f
            // Black while within the limit, amber when it runs ahead of the month, red once it is passed.
            val ringCol = when { frac > 1f -> if (dark) Color(0xFFF07070) else Color(0xFFD64545)
                frac > elapsed + 0.1f && frac >= 0.5f -> if (dark) Color(0xFFF2C25A) else Color(0xFF9A6A00); else -> if (dark) Color(0xFFE8E8E8) else ZColor.Ink }
            val t = ((pop.value * 1.6f) - i * 0.1f).coerceIn(0f, 1f)
            val tint = bubbleTint(c)
            val rim = lerp(tint, if (dark) Color.Black else Color(0xFF2B2B2B), if (dark) 0.18f else 0.10f)
            // Quiet glass balls: a pale tint, a soft light from the top left, one small shine and a shadow under each.
            Box(Modifier.offset(k * (cx - r), k * (cy - r)).size(k * r * 2).graphicsLayer { scaleX = t; scaleY = t; alpha = t }
                .shadow(if (dark) 0.dp else 8.dp, CircleShape, ambientColor = Color(0x1A101412), spotColor = Color(0x33101412))
                .clip(CircleShape).background(tint)
                .drawWithContent {
                    drawCircle(Brush.radialGradient(0f to Color.Transparent, 0.62f to Color.Transparent, 1f to rim, center = Offset(size.width * 0.42f, size.height * 0.36f), radius = size.width * 0.72f))
                    drawCircle(Brush.radialGradient(0f to Color.White.copy(alpha = if (dark) 0.10f else 0.70f), 1f to Color.Transparent,
                        center = Offset(size.width * 0.34f, size.height * 0.24f), radius = size.width * 0.58f))
                    val sw = size.width * 0.24f; val sh = size.width * 0.13f; val at = Offset(size.width * 0.19f, size.height * 0.12f); val mid = at + Offset(sw / 2, sh / 2)
                    rotate(-32f, mid) { scale(1f, sh / sw, mid) { drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = if (dark) 0.35f else 0.95f), Color.White.copy(alpha = 0f)), mid, sw / 2), sw / 2, mid) } }
                    drawContent()
                }
                .clickable { s.open(Page.Category(c)) }.semantics { contentDescription = catName(c) + ", " + money(v) + if (limit > 0) " of " + money(limit) else "" },
                contentAlignment = Alignment.Center) {
                // A ring only where there is a limit; none reads as "0% used".
                if (limit > 0) Canvas(Modifier.fillMaxSize().padding(1.5.dp)) {
                    val w = 4.dp.toPx(); val sz = Size(size.width - w, size.height - w); val o = Offset(w / 2, w / 2)
                    drawArc(if (dark) Color(0x1AFFFFFF) else Color(0x14101412), 0f, 360f, false, o, sz, style = Stroke(w))
                    if (frac > 0) drawArc(ringCol, -90f, 360f * frac.coerceAtMost(1f) * t, false, o, sz, style = Stroke(w, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Every bubble says what it is: the icon grows with the bubble (28 down to 14), in quiet grey.
                    val ic = PhMore.forCategory(c); val sz = k * (r * 0.5f)
                    if (ic != null || c == "Unknown" || c == "Uncategorised" || c.isBlank()) (ic ?: PhMore.Question).let { g -> Box(Modifier.size(sz)) {
                        Icon(g.tone, null, Modifier.fillMaxSize(), tint = grey.copy(alpha = 0.55f)); Icon(g.line, null, Modifier.fillMaxSize(), tint = grey) } }
                    else CatGlyph(c, sz, grey, grey)
                    // The bubble keeps its size, so its words are drawn smaller at large text rather than losing letters or digits.
                    val inner = Modifier.widthIn(max = k * if (limit > 0) minOf(r * 1.55f, r * 2f - 18f) else r * 1.55f)
                    if (r > 40) FitText(catName(c), ZColor.Ink.copy(alpha = 0.75f), if (r > 50) 12.sp else 11.sp, fontWeight = FontWeight.Medium, minScale = 0.5f, modifier = inner)
                    FitText(kMoney(v), ZColor.Ink, if (r > 44) 15.sp else 12.sp, fontWeight = FontWeight.SemiBold, minScale = 0.4f, modifier = inner)
                }
            }
        }
    }
    if (all.size > SPOTS.size) {
        val rest = all.drop(SPOTS.size)
        Text("and ${plural(rest.size, "more category", "more categories")}, ${money(rest.sumOf { it.second })}", color = RevMuted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 4.dp))
    }
}

@Composable private fun Color.compositeOverCard(): Color {
    val b = ZColor.Card; val a = alpha
    return Color(red * a + b.red * (1 - a), green * a + b.green * (1 - a), blue * a + b.blue * (1 - a), 1f)
}

// ---- Your story: swipeable frames ----
private class Frame(val bg: Color, val fg: Color, val body: @Composable (Color) -> Unit)

@Composable private fun frameColors(i: Int): Pair<Color, Color> = if (ZTheme.dark) listOf(
    Color(0xFF141414) to Color.White, Color(0xFF2E1D12) to Color(0xFFF7DCC8), Color(0xFF12233A) to Color(0xFFD2E4F8),
    Color(0xFF1A1A1A) to Color(0xFFF5F5F5), Color(0xFF2A2312) to Color(0xFFEEDDB4))[i]
else listOf(Color(0xFF141414) to Color.White, Color(0xFFFBE6D6) to Color(0xFF5A2A08), Color(0xFFDCEAF9) to Color(0xFF0E3561),
    Color.White to Color(0xFF141414), Color(0xFFF4ECDC) to Color(0xFF4A3A12))[i]

@Composable private fun Story(s: AppState, rows: List<Row>, inPeriod: List<Row>, p: String, months: List<String>, totals: Map<String, Double>) {
    val n = months.size
    val total = totals.values.sum()
    val now = Dates.todayMonth()
    // The plan: the monthly budget, or else your usual month (the 6 months before).
    val usual = remember(rows, months.first()) { Analytics.monthsUpTo(Dates.shiftMonth(months.first(), -1), 6).map { monthSpend(rows, it) }.filter { it > 0 }.let { if (it.isEmpty()) 0.0 else it.average() } }
    val perMonth = if (s.monthlyBudget > 0) s.monthlyBudget else usual
    val plan = perMonth * n
    val planWord = if (s.monthlyBudget > 0) "plan" else "your usual month"
    val bigDay = remember(inPeriod) { inPeriod.groupBy { it.date }.mapValues { Analytics.summarize(it.value).spent }.maxByOrNull { it.value } }
    val name = if (n == 1) Dates.monthLong(months.first()) else Period.name(p, months.last())
    val frames = mutableListOf<Frame>()
    val c0 = frameColors(0)
    frames += Frame(c0.first, c0.second) { fg ->
        Text(if (p == "month") Dates.monthLong(months[0]) + if (months[0] == now) " so far" else "" else name, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(16.dp))
        Ring(total, plan, planWord, fg)
        Spacer(Modifier.height(16.dp))
        val left = MonthCycle.range(now).second.let { Dates.daysBetween(Dates.today(), it) }
        Text(when {
            p != "month" -> money(total / n) + " a month on average"
            plan <= 0 -> "Your first month here"
            months[0] == now && total <= plan -> money(plan - total) + if (left <= 0) " left for today" else " left for " + plural(left, "day", "days")
            total <= plan -> money(plan - total) + " under $planWord"
            else -> money(total - plan) + " over $planWord"
        }, color = fg, fontSize = 15.sp, lineHeight = 22.sp)
    }
    if (p == "month") {
        val m = months[0]; val prev = Dates.shiftMonth(m, -1)
        val cur = remember(rows, m) { Analytics.categoryTotals(rows, m, "All") }
        // While the month runs, compare with the same days of last month.
        val cut = if (m == now) MonthCycle.dayIndex(m, Dates.today()) else 99
        val old = remember(rows, prev, cut) { Analytics.categoryTotals(rows.filter { MonthCycle.monthOf(it.date) != prev || MonthCycle.dayIndex(prev, it.date) <= cut }, prev, "All") }
        val days = if (m == now) MonthCycle.range(m).let { (a, _) -> ", ${a.substring(8).toInt()}–${Dates.today().substring(8).toInt()}" } else ""
        if (old.values.sum() > 0 && cur.values.sum() > 0) {
            val deltas = (cur.keys + old.keys).map { it to (cur[it] ?: 0.0) - (old[it] ?: 0.0) }.sortedByDescending { it.second }
            val up = deltas.first(); val dn = deltas.last()
            // The line counts the same days of each month as the words above it, so 'Up' never sits over a line going down.
            fun spark(c: String) = Analytics.monthsUpTo(m, 6).map { mm -> Analytics.categoryTotals(rows.filter { MonthCycle.monthOf(it.date) != mm || MonthCycle.dayIndex(mm, it.date) <= cut }, mm, "All")[c] ?: 0.0 }
            val (b1, f1) = frameColors(1)
            frames += Frame(b1, f1) { fg ->
                val a = cur[up.first] ?: 0.0; val b = old[up.first] ?: 0.0
                val pc = if (b > 0) Math.round((a - b) / b * 100).toInt() else null
                StoryHead(up.first, fg)
                Text(when { pc == null -> if (m == now) "New this month" else "New in ${Period.short(m)}"; pc > 0 -> "Up $pc%"; pc < 0 -> "Down ${-pc}%"; else -> "No change" },
                    color = fg, fontSize = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.035f).em, lineHeight = 40.sp)
                Text("${money(a)} ${if (m == now) "this month" else "in " + Period.short(m)} vs ${money(b)} in ${Period.short(prev)}", color = fg.copy(alpha = 0.8f), fontSize = 15.sp, lineHeight = 22.sp)
                val lim = s.budgets[up.first] ?: 0.0
                if (lim > 0) Text(if (a <= lim) "${money(lim - a)} left of your ${kMoney(lim)} limit" else "${money(a - lim)} over your ${kMoney(lim)} limit",
                    color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
                Spark(spark(up.first), catColor(up.first))
            }
            val (b2, f2) = frameColors(2)
            frames += Frame(b2, f2) { fg ->
                StoryHead(dn.first, fg)
                Text((if (dn.second < 0) "Down to " else "Steady at ") + money(cur[dn.first] ?: 0.0), color = fg, fontSize = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.035f).em, lineHeight = 40.sp)
                Text(if (dn.second < 0) "${money(-dn.second)} less than ${Dates.monthLong(prev)}." else "Only ${money(dn.second)} more than ${Dates.monthLong(prev)}.", color = fg.copy(alpha = 0.8f), fontSize = 15.sp, lineHeight = 22.sp)
                Spark(spark(dn.first), catColor(dn.first))
            }
            val (b3, f3) = frameColors(3)
            frames += Frame(b3, f3) { fg ->
                val diff = cur.values.sum() - old.values.sum()
                val top = deltas.sortedByDescending { kotlin.math.abs(it.second) }.take(5).sortedByDescending { it.second }
                val mx = top.maxOfOrNull { kotlin.math.abs(it.second) }?.coerceAtLeast(1.0) ?: 1.0
                Text("Compared with ${Period.short(prev)}$days", color = fg.copy(alpha = 0.7f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("${money(kotlin.math.abs(diff))} ${if (diff > 0) "more" else "less"} overall", color = fg, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.03f).em, lineHeight = 28.sp)
                Spacer(Modifier.height(8.dp))
                val widest = top.map { kMoney(kotlin.math.abs(it.second)) }.maxByOrNull { it.length }.orEmpty()
                top.forEachIndexed { i, (c, v) -> Diverge(c, v, mx, fg, i, widest) }
                // The key for the colours.
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(Up)); Text(" More", color = fg.copy(alpha = 0.7f), fontSize = 12.sp)
                    Spacer(Modifier.width(16.dp))
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(DownC)); Text(" Less", color = fg.copy(alpha = 0.7f), fontSize = 12.sp)
                }
            }
        }
    } else {
        val byCat = remember(inPeriod) { Analytics.byCategory(inPeriod) }
        byCat.firstOrNull()?.let { (c, v) ->
            val (b1, f1) = frameColors(1)
            frames += Frame(b1, f1) { fg ->
                StoryHead(c, fg, "Biggest category")
                Text("${catName(c)}, ${money(v)}", color = fg, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.035f).em, lineHeight = 34.sp)
                Text("${if (total > 0) Math.round(v / total * 100) else 0}% of everything you spent in $name.", color = fg.copy(alpha = 0.8f), fontSize = 15.sp, lineHeight = 22.sp)
            }
        }
        val sorted = totals.entries.sortedByDescending { it.value }
        val (b2, f2) = frameColors(2)
        frames += Frame(b2, f2) { fg ->
            StoryTile(PhMore.CalendarDot, Color(0xFF2F7FD8))
            Spacer(Modifier.height(16.dp))
            Text("Highest and lowest month", color = fg.copy(alpha = 0.7f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text("${Dates.monthLong(sorted.first().key)}, ${money(sorted.first().value)}", color = fg, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.035f).em, lineHeight = 34.sp)
            Text("${Dates.monthLong(sorted.last().key)} was the lowest at ${money(sorted.last().value)}.", color = fg.copy(alpha = 0.8f), fontSize = 15.sp, lineHeight = 22.sp)
        }
    }
    bigDay?.let { (d, v) ->
        val (b4, f4) = frameColors(4)
        frames += Frame(b4, f4) { fg ->
            StoryTile(PhMore.CalendarDot, InGold)
            Spacer(Modifier.height(16.dp))
            Text("Biggest day", color = fg.copy(alpha = 0.7f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("${dayLabel(d)}, ${money(v)}", color = fg, fontSize = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.035f).em, lineHeight = 40.sp)
            Text(if (p == "month" && months[0] == now) "Your highest spending day this month." else if (p == "month") "Your highest spending day in ${Dates.monthLong(months[0])}."
                else "Your highest spending day in $name.", color = fg.copy(alpha = 0.8f), fontSize = 15.sp, lineHeight = 22.sp)
            Spacer(Modifier.height(16.dp))
            Box(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).background(fg).clickable(role = Role.Button) {
                // Payments, filtered to that day (a chip there takes the filter off again).
                s.period = "month"; s.month = MonthCycle.monthOf(d); s.payFilter = PayFilter(day = d); s.view = Tab.PAYEES
            }.padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
                // Dark words on a light button and light words on a dark one, whatever the frame's text colour is.
                Text("See that day", color = if (fg.luminance() > 0.5f) Color(0xFF141414) else Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
    val pager = rememberPagerState { frames.size }
    val last = frames.lastIndex
    LaunchedEffect(p, months.last()) { pager.scrollToPage(0) }
    val still = rememberReduceMotion()
    val scope = rememberCoroutineScope()
    val slide = remember { tween<Float>(450, easing = androidx.compose.animation.core.CubicBezierEasing(0.32f, 0.72f, 0f, 1f)) }
    // The story plays only while you can see it, and a finger held on it pauses it, as in the design.
    var held by remember { mutableStateOf(false) }
    var seen by remember { mutableStateOf(false) }
    val play = seen && !held && !still && !pager.isScrollInProgress
    // Each frame runs 5 seconds, then the next. The slide runs in the story's own scope: started from the timer itself it was
    // cancelled at the halfway point, when the page number changes, and the card stopped between two frames.
    val run = remember { Animatable(0f) }
    var runOf by remember { mutableIntStateOf(-1) }
    LaunchedEffect(pager.settledPage, frames.size, play) {
        if (runOf != pager.settledPage) { runOf = pager.settledPage; run.snapTo(0f) }
        if (!play) return@LaunchedEffect
        run.animateTo(1f, tween(((1f - run.value) * 5000).toInt(), easing = androidx.compose.animation.core.LinearEasing))
        val next = pager.settledPage + 1
        if (next <= last) scope.launch { pager.animateScrollToPage(next, animationSpec = slide) }
    }
    // Whatever stopped a slide (a touch, a new month, a scroll of the page), the story always comes to rest on a whole frame.
    LaunchedEffect(pager.isScrollInProgress, held) {
        if (!pager.isScrollInProgress && !held && pager.currentPageOffsetFraction != 0f) pager.animateScrollToPage(pager.currentPage, animationSpec = slide)
    }
    // At least 420 high, and taller when large text needs it, so the last line is never cut.
    Box(Modifier.fillMaxWidth().heightIn(min = 420.dp).storyShadow().clip(RoundedCornerShape(28.dp))
        .onGloballyPositioned { val h = it.size.height; seen = h > 0 && it.boundsInWindow().height >= h * 0.5f }
        // The left third goes back, the right third goes on; the middle only pauses while held.
        .pointerInput(frames.size) { detectTapGestures(onPress = { held = true; try { tryAwaitRelease() } finally { held = false } }, onLongPress = {}) { o ->
            val next = pager.settledPage + if (o.x > size.width * 0.7f) 1 else if (o.x < size.width * 0.3f) -1 else 0
            if (next != pager.settledPage && next in frames.indices) scope.launch { pager.animateScrollToPage(next, animationSpec = slide) }
        } }) {
        HorizontalPager(pager, Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) { i ->
            val f = frames[i]
            // Each frame's parts rise in one after the other as it comes up. A frame you only peeked away from doesn't start over.
            val ms = remember { Animatable(if (still) STORY_IN else 0f) }
            val on = seen && pager.targetPage == i
            LaunchedEffect(on) {
                if (still || !on) return@LaunchedEffect
                if (pager.settledPage != i) ms.snapTo(0f)
                ms.animateTo(STORY_IN, tween((STORY_IN - ms.value).toInt(), easing = androidx.compose.animation.core.LinearEasing))
            }
            CompositionLocalProvider(LocalStoryMs provides { ms.value }) {
                RiseColumn(Modifier.fillMaxWidth().heightIn(min = 420.dp).background(f.bg).padding(start = 22.dp, end = 22.dp, top = 40.dp, bottom = 22.dp)
                    .semantics { contentDescription = "${i + 1} of ${frames.size}" }, centered = i == 0) { f.body(f.fg) }
            }
        }
        val fg = frames[pager.currentPage.coerceIn(0, last)].fg
        val at = pager.settledPage
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            frames.indices.forEach { i -> Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(fg.copy(alpha = 0.2f)).drawBehind {
                val fill = when { i < at -> 1f; i == at -> if (still) 1f else run.value; else -> 0f }
                drawRoundRect(fg.copy(alpha = 0.92f), size = Size(size.width * fill, size.height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2))
            }) }
        }
    }
}

private const val STORY_IN = 1500f
private val LocalStoryMs = staticCompositionLocalOf<() -> Float> { { STORY_IN } }
/** How far a part that starts [from] ms into its frame and takes [dur] ms has come. */
private fun inAt(ms: Float, from: Float, dur: Float) = ZEaseOut.transform(((ms - from) / dur).coerceIn(0f, 1f))

private fun Modifier.storyShadow() = if (ZTheme.dark) this else this.shadow(10.dp, RoundedCornerShape(28.dp), ambientColor = Color(0x14000000), spotColor = Color(0x24000000))

// The frame's parts, in the middle of its height, each fading in and rising 14 a moment after the one above it.
@Composable private fun RiseColumn(mod: Modifier, centered: Boolean, content: @Composable () -> Unit) {
    val ms = LocalStoryMs.current
    androidx.compose.ui.layout.Layout(content, mod) { ms0, c ->
        val pl = ms0.map { it.measure(c.copy(minWidth = 0, minHeight = 0)) }
        val total = pl.sumOf { it.height }; val h = maxOf(c.minHeight, total)
        layout(c.maxWidth, h) {
            var y = (h - total) / 2; var n = 0
            pl.forEach { q ->
                val from = n * 60f; if (q.width > 0) n++
                q.placeWithLayer(if (centered) (c.maxWidth - q.width) / 2 else 0, y) { val k = inAt(ms(), from, 500f); alpha = k; translationY = (1 - k) * 14.dp.toPx() }
                y += q.height
            }
        }
    }
}

private fun storyTileBg(tint: Color) = if (ZTheme.dark) tint.copy(alpha = 0.22f).compositeOver(Color(0xFF1A1A1A)) else tint.copy(alpha = 0.22f).compositeOver(Color.White)

@Composable private fun StoryTile(ic: PhIcon, tint: Color) =
    Box(Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(storyTileBg(tint)), contentAlignment = Alignment.Center) {
        InkDuo(ic, 36.dp, tint)
    }

@Composable private fun StoryHead(c: String, fg: Color, label: String = catName(c)) {
    if (PhMore.forCategory(c) != null) PhTile(catIcon(c), catColor(c), PhMove.POP, c, tileSize = 64.dp, iconSize = 36.dp, corner = 20.dp, tileColor = storyTileBg(catColor(c)))
    else Box(Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(storyTileBg(catColor(c))), contentAlignment = Alignment.Center) { CatGlyph(c, 36.dp) }
    Spacer(Modifier.height(16.dp))
    Text(label, color = fg.copy(alpha = 0.7f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
}

@Composable private fun Ring(v: Double, plan: Double, word: String, fg: Color) {
    // With nothing to compare (a first month, no plan), the ring stays empty rather than looking used up.
    val share = if (plan > 0) (v / plan).toFloat().coerceAtMost(1f) else 0f
    val ms = LocalStoryMs.current
    Box(Modifier.size(190.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 15.dp.toPx(); val sz = Size(size.width - w, size.height - w); val o = Offset(w / 2, w / 2)
            drawArc(fg.copy(alpha = 0.15f), 0f, 360f, false, o, sz, style = Stroke(w))
            drawArc(InGold, -90f, 360f * share * inAt(ms(), 150f, 1100f), false, o, sz, style = Stroke(w, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Kept inside the ring: a crore total or large text draws a little smaller instead of running over the gold.
            FitText(money(v), fg, 30.sp, fontWeight = FontWeight.SemiBold, minScale = 0.45f, style = BigNum, modifier = Modifier.widthIn(max = 140.dp))
            if (plan > 0) Text(if (word == "plan") "of ${money(plan)} plan" else "${money(plan)} usual", color = fg.copy(alpha = 0.6f), fontSize = 13.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, modifier = Modifier.widthIn(max = 140.dp))
        }
    }
}

@Composable private fun Spark(v: List<Double>, col: Color) {
    val ms = LocalStoryMs.current
    Box(Modifier.fillMaxWidth().padding(top = 20.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(183.dp, 80.dp)) {
            val w = 7.dp.toPx()
            val lo = v.minOrNull() ?: 0.0; val hi = v.maxOrNull() ?: 0.0; val span = (hi - lo).takeIf { it > 0 } ?: 1.0
            val st = (size.width - w) / (v.size - 1).coerceAtLeast(1)
            val line = Path().apply { v.forEachIndexed { i, x ->
                val px = w / 2 + i * st; val py = w / 2 + (size.height - w) * (1 - ((x - lo) / span).toFloat())
                if (i == 0) moveTo(px, py) else lineTo(px, py) } }
            // The line draws itself from left to right.
            val pm = PathMeasure().apply { setPath(line, false) }
            val part = Path(); pm.getSegment(0f, pm.length * inAt(ms(), 350f, 1100f), part, true)
            drawPath(part, col, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

// One category's change, as in the design: its icon and name, then a bar from the middle line, to the right in red for more and
// to the left in green for less, with the amount past the bar's end in the same colour. At large text the name goes above its bar.
@Composable private fun Diverge(c: String, v: Double, mx: Double, fg: Color, i: Int, widest: String) {
    val col = if (v > 0) Up else DownC
    val ms = LocalStoryMs.current
    val big = LocalDensity.current.fontScale >= 1.3f
    val name: @Composable (Modifier) -> Unit = { m -> Row(m, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(storyTileBg(catColor(c))), contentAlignment = Alignment.Center) { CatGlyph(c, 16.dp) }
        Spacer(Modifier.width(8.dp))
        FitText(catName(c), fg, 14.sp, fontWeight = FontWeight.Medium, minScale = 0.7f)
    } }
    val bar: @Composable (Modifier) -> Unit = { m ->
        val tm = rememberTextMeasurer()
        val style = androidx.compose.material3.LocalTextStyle.current.copy(color = col, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        val label = remember(v, style) { tm.measure((if (v > 0) "+" else "−") + kMoney(kotlin.math.abs(v)), style, maxLines = 1, softWrap = false) }
        val most = remember(widest, style) { tm.measure("+$widest", style, maxLines = 1, softWrap = false).size.width }
        Canvas(m) {
            val mid = size.width / 2; val gap = 6.dp.toPx(); val h = 16.dp.toPx(); val y = (size.height - h) / 2
            drawLine(fg.copy(alpha = 0.12f), Offset(mid, 0f), Offset(mid, size.height), 1.dp.toPx())
            // The longest bar takes 30% of the row, or less when the amount beside it needs the room.
            val room = minOf(size.width * 0.30f, mid - gap - most).coerceAtLeast(10.dp.toPx())
            val len = ((kotlin.math.abs(v) / mx).toFloat() * room).coerceAtLeast(3.dp.toPx()) * inAt(ms(), 200f + 60f * i, 700f)
            val r = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx())
            val box = androidx.compose.ui.geometry.Rect(Offset(if (v > 0) mid else mid - len, y), Size(len, h)); val z = androidx.compose.ui.geometry.CornerRadius.Zero
            drawPath(Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(box, if (v > 0) z else r, if (v > 0) r else z, if (v > 0) r else z, if (v > 0) z else r)) }, col)
            drawText(label, topLeft = Offset(if (v > 0) mid + len + gap else mid - len - gap - label.size.width, (size.height - label.size.height) / 2f), alpha = inAt(ms(), 500f + 60f * i, 400f))
        }
    }
    val say = Modifier.semantics(mergeDescendants = true) { contentDescription = catName(c) + ", " + money(kotlin.math.abs(v)) + if (v > 0) " more" else " less" }
    if (big) Column(Modifier.fillMaxWidth().then(say).padding(top = 4.dp)) { name(Modifier.fillMaxWidth()); bar(Modifier.fillMaxWidth().height(28.dp)) }
    else Row(Modifier.fillMaxWidth().height(44.dp).then(say), verticalAlignment = Alignment.CenterVertically) { name(Modifier.width(112.dp)); Spacer(Modifier.width(8.dp)); bar(Modifier.weight(1f).fillMaxHeight()) }
}

// ---- Month by month: bars that follow the picked period ----
@Composable private fun MonthByMonth(s: AppState, rows: List<Row>, p: String) {
    val months = if (p == "month") Analytics.monthsUpTo(s.month, 6) else Period.months(p, s.month)
    val vals = remember(rows, months) { months.map { monthSpend(rows, it) } }
    val now = Dates.todayMonth(); val today = Dates.today()
    // The running month's estimate, as Home works it out (spent, bills still due, everyday spending for the days left).
    val expected by produceState<Double?>(null, rows, s.reminders, months) {
        value = if (now !in months) null else withContext(Dispatchers.Default) {
            val (a, b) = MonthCycle.range(now)
            val due = s.reminders.filter { it.dueDate in today..b && !it.done && s.reminderState[it.id] != true }
            Forecast.estimate(rows, now, today, java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY), spendBetween(rows, a, b),
                due.sumOf { it.amount }, due.mapNotNull { it.counterparty }, s.fixedPlan, s.fixedPaid)?.let { Forecast.round(it.estimate, Forecast.step(it)) }
        }
    }
    var sel by remember(months) { mutableStateOf(months.lastIndex) }
    val past = vals.dropLast(1).filter { it > 0 }
    val usual = if (past.isEmpty()) 0.0 else past.average()
    val shown = vals.mapIndexed { i, v -> if (months[i] == now) maxOf(v, expected ?: 0.0) else v }
    val max = ((shown.maxOrNull() ?: 0.0) * 1.08).coerceAtLeast(1.0)
    CardBox {
        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val span = if (months.size == 1) Period.short(months.first()) else "${Period.short(months.first())} – ${Period.short(months.last())}"
            // No earlier month yet: no usual to state.
            listOf(span to kMoney(vals.sum()), "Usual month" to (if (usual > 0) kMoney(usual) else "Not yet")).forEach { (l, v) ->
                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(ZColor.Ink.copy(alpha = 0.04f)).padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(l, color = RevMuted, fontSize = 12.sp); Text(v, color = ZColor.Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        val isNow = months[sel] == now && expected != null
        val v = if (isNow) shown[sel] else vals[sel]
        Text(if (isNow) Dates.monthLong(now) + ", expected" else Dates.monthLong(months[sel]) + " " + months[sel].take(4), color = RevMuted, fontSize = 13.sp)
        Text(kMoney(v), color = ZColor.Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, style = androidx.compose.material3.LocalTextStyle.current.merge(BigNum), modifier = Modifier.padding(vertical = 2.dp))
        if (usual > 0 && v > 0) { val d = v - usual
            if (kotlin.math.abs(d) < 1) Text("Same as your usual", color = RevMuted, fontSize = 13.sp)
            else Text((if (d > 0) "▲ " else "▼ ") + kMoney(kotlin.math.abs(d)) + if (d > 0) " over your usual" else " under your usual",
                color = if (d > 0) Up else DownC, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
        Spacer(Modifier.height(20.dp))
        val ink = RevInk; val grey = ZColor.Ink.copy(alpha = 0.12f); val muted = RevMuted
        // The bars' own height is measured, so the usual line sits on the same scale as the bars at any text size.
        var barPx by remember { mutableIntStateOf(0) }
        val dens = LocalDensity.current
        val side = when { months.size > 6 -> 2.dp; months.size <= 3 -> 14.dp; else -> 4.dp }
        Box(Modifier.fillMaxWidth().height(174.dp)) {
            Row(Modifier.fillMaxSize()) {
                months.forEachIndexed { i, m ->
                    Column(Modifier.weight(1f).fillMaxHeight().clickable { sel = i }
                        .semantics { contentDescription = Dates.monthLong(m) + ", " + money(shown[i]) + if (m == now && expected != null) " expected" else "" },
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        val corner = if (months.size > 6) 5.dp else 8.dp
                        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = side).then(if (i == 0) Modifier.onSizeChanged { barPx = it.height } else Modifier), contentAlignment = Alignment.BottomCenter) {
                            if (m == now && expected != null && shown[i] > vals[i]) Canvas(Modifier.fillMaxWidth().fillMaxHeight((shown[i] / max).toFloat())) {
                                // Drawn just inside its box, so the dashes show only above the solid bar.
                                val w = 1.5.dp.toPx(); val r = androidx.compose.ui.geometry.CornerRadius(corner.toPx()); val o = Offset(w / 2, w / 2); val sz = Size(size.width - w, size.height - w)
                                drawRoundRect(InGold.copy(alpha = 0.10f), cornerRadius = r)
                                drawRoundRect(InGold, o, sz, r, Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))))
                            }
                            Box(Modifier.fillMaxWidth().fillMaxHeight((vals[i] / max).toFloat()).clip(RoundedCornerShape(corner)).background(if (i == sel) ink else grey))
                        }
                        // One line, drawn smaller at large text, so every bar keeps the same bottom line and can be compared.
                        FitText(if (months.size > 6) Period.short(m).take(1) else Period.short(m), if (i == sel) ZColor.Ink else muted, 12.sp,
                            fontWeight = if (i == sel) FontWeight.SemiBold else FontWeight.Normal, minScale = 0.4f,
                            modifier = Modifier.padding(top = 6.dp).height(with(dens) { 18.sp.toDp() }))
                    }
                }
            }
            if (usual > 0 && barPx > 0) {
                val y = 1f - (usual / max).toFloat()
                val yDp = with(dens) { (barPx * y).toDp() }
                Canvas(Modifier.fillMaxWidth().height(with(dens) { barPx.toDp() })) {
                    val yy = size.height * y
                    drawLine(muted.copy(alpha = 0.6f), Offset(0f, yy), Offset(size.width, yy), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
                }
                // Above the line at the right, as in the design; at the left when a taller bar stands there; on the card's colour when both sides are taken.
                val under = if (months.size > 6) 3 else if (months.size <= 3) 1 else 2
                val rightFree = shown.takeLast(under).all { it <= usual * 1.01 }; val leftFree = shown.take(under).all { it <= usual * 1.01 }
                FitText("Usual ${kMoney(usual)}", muted, 11.sp, minScale = 0.6f, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(if (rightFree || !leftFree) Alignment.TopEnd else Alignment.TopStart)
                    .offset(y = yDp - 18.dp).then(if (rightFree || leftFree) Modifier else Modifier.background(ZColor.Card, RoundedCornerShape(4.dp))).padding(horizontal = 4.dp))
            }
        }
        if (now in months && sel == months.indexOf(now)) {
            val left = Dates.daysBetween(today, MonthCycle.range(now).second)
            Spacer(Modifier.height(8.dp))
            Text("${kMoney(vals[sel])} spent so far · " + if (left <= 0) "last day" else "${plural(left, "day", "days")} left", color = RevMuted, fontSize = 13.sp)
        }
    }
}
