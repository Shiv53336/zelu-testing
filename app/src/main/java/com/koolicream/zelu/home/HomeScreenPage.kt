package com.koolicream.zelu

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Home, exactly as in the approved mock (design/mock/final.html): the period, the big figure with its arrows, what is safe
// to spend a day, the chart, the last three payments and the bank cards.

internal const val HOME_MASK = "₹••••"
private fun amount(v: Double) = if (Privacy.hideBalance) HOME_MASK else money(v)

/** Bills with their marks, worked out once off the main thread, for Home's safe line and the count on the Bills tab. */
internal class BillBook(val bills: List<Reminder>, val auto: Set<String>)

@Composable internal fun rememberBillBook(s: AppState): BillBook? {
    val ctx = LocalContext.current; val today = Dates.today()
    val book by produceState<BillBook?>(null, s.reminders, s.rows, s.fixedPlan, today) {
        value = withContext(Dispatchers.Default) {
            try { allBills(ctx, s.reminders, s.rows, today).let { BillBook(it, autoSettledReminders(it, s.rows)) } }
            catch (e: Exception) { CrashLog.warn("BillBook", e); null }
        }
    }
    return book
}

/** What Home needs from the app's state, worked out again only when one of them changes. */
private class HomeState(val numbers: HomeNumbers, val view: HomeView, val period: HomePeriod)

@Composable private fun rememberHomeState(s: AppState): HomeState {
    val today = Dates.today(); val rule = MonthCycle.rule
    val numbers = remember(s.rows, s.excludeEmi, s.monthlyBudget, s.smsOk, today, rule) {
        HomeNumbers(spendByDay(spendRowsOf(s)), s.monthlyBudget, today, s.rows.minOfOrNull { it.date }, s.smsOk)
    }
    val p = s.homePeriod
    val view = remember(numbers, p) { numbers.view(p) }
    return HomeState(numbers, view, p)
}

@Composable internal fun HomePage(s: AppState, book: BillBook?) {
    val h = rememberHomeState(s)
    val v = h.view; val p = h.period
    var periodOpen by remember { mutableStateOf(false) }
    var safeOpen by remember { mutableStateOf(false) }
    val monthEnd = MonthCycle.range(h.numbers.now).second
    val safe = remember(book, s.reminderState, s.monthlyBudget, v.total, s.excludeEmi) {
        if (!p.isNow || book == null) null
        else safeToSpend(s.monthlyBudget, v.total, book.bills, s.reminderState, book.auto, Dates.today(), monthEnd, s.excludeEmi)
    }
    Column(Modifier.fillMaxWidth().testTag("home")) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(16.dp))
            PeriodButton(v) { periodOpen = true }
            Figure(v, onStep = { s.showOnHome(h.numbers.step(p, it)) })
            if (p.isNow) SafeLine(s, safe) { safeOpen = true }
            Spacer(Modifier.height(24.dp))
            HomeChartView(v.chart, playKey = listOf(p, Look.skin))
            // The mock keeps 16 for the pace line even in the running month, when the line itself isn't shown.
            Spacer(Modifier.height(16.dp))
            v.pace?.let { PaceLine(it) }
            if (v.pastMonth == null) Recent(s)
        }
        Spacer(Modifier.height(36.dp))
        BankRow(s)
        v.pastMonth?.let { name -> Column(Modifier.padding(horizontal = 16.dp)) { PastMonth(s, name, v) } }
    }
    if (periodOpen) HomePeriodSheet(h.numbers, p, onPick = { periodOpen = false; s.showOnHome(it) }) { periodOpen = false }
    if (safeOpen && safe != null) SafeSheet(safe, s.monthlyBudget, onBills = { safeOpen = false; s.view = Tab.DUES }) { safeOpen = false }
}

@Composable private fun PeriodButton(v: HomeView, onClick: () -> Unit) {
    val c = Look.colors
    Row(Modifier.heightIn(min = 44.dp).pressable(0.98f, onClick = onClick).testTag("home-period").semantics(mergeDescendants = true) { contentDescription = v.title + ", " + v.range + ", change period" },
        verticalAlignment = Alignment.CenterVertically) {
        AnimatedContent(v.title, transitionSpec = { (fadeIn(tween(240, easing = Look.easeOut)) + slideInVertically(tween(240, easing = Look.easeOut)) { it / 5 }) togetherWith fadeOut(tween(90)) }, label = "period") {
            Text(it, color = c.ink2, style = Look.text(16f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.clearAndSetSemantics { })
        }
        Spacer(Modifier.width(6.dp))
        LineIcon(LineIcons.DOWN, c.ink2, size = 16.dp)
    }
}

/** The total, counting up to its value, drawn smaller rather than cut when it is long or the phone is narrow. */
@Composable private fun Figure(v: HomeView, onStep: (Int) -> Unit) {
    val c = Look.colors; val still = noMotion(); val hidden = Privacy.hideBalance
    val shown = remember { Animatable(if (still) v.total.toFloat() else 0f) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(v.total) {
        if (still) shown.snapTo(v.total.toFloat()) else shown.animateTo(v.total.toFloat(), tween(if (first[0]) 1000 else 700, easing = Look.easeCount))
        first[0] = false
    }
    val screen = LocalConfiguration.current.screenWidthDp
    val final = if (hidden) HOME_MASK else money(v.total)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BoxWithConstraints(Modifier.weight(1f).padding(top = 8.dp, end = 12.dp)) {
            val style = Look.text(52f, FontWeight.SemiBold, Look.fonts.figure, line = 1.em, spacing = (-0.025f).em)
            val measurer = rememberTextMeasurer(); val density = LocalDensity.current
            val room = with(density) { maxWidth.toPx() }
            val wish = (screen * 0.145f).coerceIn(44f, 56f).let { if (final.length > 7) kotlin.math.floor((screen - 32 - 112) / (final.length * 0.6f)).coerceIn(32f, 46f) else it }
            val size = remember(final, room, style, density, wish) {
                val w = measurer.measure(final, style.copy(fontSize = wish.sp), softWrap = false, maxLines = 1).size.width
                if (w <= room) wish else wish * room / w * 0.99f
            }
            val now = if (hidden) HOME_MASK else if (shown.isRunning) money(shown.value.toDouble()) else final
            Text(now, color = c.figure, style = style.copy(fontSize = size.sp), maxLines = 1, softWrap = false,
                modifier = Modifier.clearAndSetSemantics { contentDescription = if (hidden) "Amount hidden" else final })
        }
        RoundButton(LineIcons.LEFT, v.prevLabel, v.canPrev) { onStep(-1) }
        Spacer(Modifier.width(8.dp))
        RoundButton(LineIcons.RIGHT, v.nextLabel, v.canNext) { onStep(1) }
    }
}

private val payday get() = if (MonthCycle.rule.payday) "payday" else "month end"
private fun AnnotatedString.Builder.strong(t: String, c: androidx.compose.ui.graphics.Color) = withStyle(SpanStyle(color = c, fontWeight = FontWeight.SemiBold)) { append(t) }

@Composable private fun SafeLine(s: AppState, safe: SafeToSpend?, onOpen: () -> Unit) {
    val c = Look.colors
    // Its place is kept while the bills are being read, so nothing below it jumps.
    val words: AnnotatedString? = when {
        s.monthlyBudget <= 0 -> buildAnnotatedString { append("Set a monthly plan to see what’s safe a day") }
        safe == null -> null
        safe.left < 0 -> buildAnnotatedString { strong(amount(-safe.left), c.warn); append(" over your plan this month") }
        safe.short -> buildAnnotatedString { strong(amount(-safe.rest), c.warn); append(" short for bills before $payday") }
        else -> buildAnnotatedString { strong(amount(safe.perDay.toDouble()), c.ink); append(" a day safe till $payday") }
    }
    Spacer(Modifier.height(4.dp))
    Box(Modifier.heightIn(min = 44.dp)) {
        if (words != null) Row(Modifier.offset(x = (-8).dp).heightIn(min = 44.dp).clip(RoundedCornerShape(22.dp))
            .pressable(0.98f) { if (s.monthlyBudget <= 0) s.budgetDlg = true else onOpen() }.testTag("home-safe").padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(words, color = c.ink2, style = Look.text(15f), modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(4.dp))
            LineIcon(LineIcons.RIGHT, c.ink3, size = 16.dp)
        }
    }
}

@Composable private fun PaceLine(p: PaceNote) {
    val c = Look.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        LineIcon(LineIcons.STEADY, c.ink2, Modifier.padding(top = 1.dp), 20.dp)
        Spacer(Modifier.width(12.dp))
        Text(buildAnnotatedString {
            when (p) {
                is PaceNote.AgainstPlan -> { append("You averaged "); strong(amount(p.average), c.ink)
                    append(" a day, " + amount(kotlin.math.abs(p.difference)) + " a day " + (if (p.difference >= 0) "under" else "over") + " the plan’s pace.") }
                is PaceNote.PerDay -> { append("About "); strong(amount(p.average), c.ink); append(" a day on average.") }
                is PaceNote.PerMonth -> { append("About "); strong(amount(p.average), c.ink); append(" a month on average.") }
            }
        }, color = c.ink2, style = Look.text(14f, line = 1.45.em))
    }
}

@Composable internal fun SectionHeading(title: String, link: String?, gap: Int = 12, onLink: () -> Unit) {
    val c = Look.colors
    Row(Modifier.fillMaxWidth().padding(top = 40.dp).heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = c.ink, style = Look.text(18f, FontWeight.SemiBold, Look.fonts.title), modifier = Modifier.weight(1f).semantics { heading() })
        if (link != null) Box(Modifier.offset(x = 8.dp).heightIn(min = 48.dp).pressable(onClick = onLink).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            Text(link, color = c.ink, style = Look.text(14f, FontWeight.SemiBold))
        }
    }
    Spacer(Modifier.height(gap.dp))
}

// ---- Recent: the last three payments on a time line ----

@Composable private fun Recent(s: AppState) {
    val today = Dates.today(); val c = Look.colors
    val list = remember(s.rows, today, MonthCycle.rule) { MonthCycle.range(Dates.todayMonth()).let { (a, b) -> s.rows.filter { it.date in a..b && isRecentKind(it) }.newestFirst() } }
    // With bank SMS on and nothing this month there is no Recent at all; without it, the empty card says where payments will show.
    if (list.isEmpty() && s.smsOk) return
    val byHand = !s.smsOk && list.isNotEmpty()
    SectionHeading("Recent", if (list.size > 3) "See all" else null, gap = if (byHand) 4 else 12) { s.view = Tab.PAYEES }
    if (byHand) { Text("Added by you", color = c.ink2, style = Look.text(13f)); Spacer(Modifier.height(12.dp)) }
    Column(Modifier.fillMaxWidth().raised(RoundedCornerShape(28.dp), c.low, c.card).padding(horizontal = 12.dp, vertical = 8.dp)) {
        if (list.isEmpty()) EmptyRecent()
        else {
            val lines = remember(list, today) { recentLines(list, today) }
            lines.forEachIndexed { i, l -> when (l) {
                is RecentLine.Pay -> PayRow(l, topLine = i > 0, bottomLine = i < lines.lastIndex) { s.detailRow = l.row }
                is RecentLine.Day -> GapRow(day = l.label, words = null)
                is RecentLine.Quiet -> GapRow(day = null, words = "${l.hours} h quiet")
            } }
        }
    }
}

/** The time line's own column: a thin line that joins one row to the next. [solid] false draws the dashes of a gap. */
@Composable private fun Rail(modifier: Modifier, up: Boolean, down: Boolean, solid: Boolean = true, dot: Boolean = true, hollow: Boolean = false) {
    val c = Look.colors
    Box(modifier.width(16.dp).fillMaxHeight().drawBehind {
        val x = size.width / 2; val mid = size.height / 2; val w = 2.dp.toPx()
        val dash = if (solid) null else PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))
        if (up || down) drawLine(c.line, Offset(x, if (up) 0f else mid), Offset(x, if (down) size.height else mid), w, pathEffect = dash)
        if (dot) { drawCircle(if (hollow) c.ink3 else c.ink, 5.dp.toPx(), Offset(x, mid)); if (hollow) drawCircle(c.card, 3.dp.toPx(), Offset(x, mid)) }
    })
}

@Composable private fun PayRow(l: RecentLine.Pay, topLine: Boolean, bottomLine: Boolean, onClick: () -> Unit) {
    val c = Look.colors; val r = l.row; val into = r.direction == Dir.CREDIT
    val name = niceName(r.counterparty?.takeIf { it.isNotBlank() } ?: catName(r.category))
    val what = if (r.kind == Kind.REFUND) "Refund" else if (into) "Received" else catName(r.category)
    val sum = if (Privacy.hideBalance) (if (into) "+" else "") + HOME_MASK else (if (into) "+" else "") + moneyExact(r.amount)
    // On a narrow phone a long name takes a second line instead of being cut.
    val lines = if (LocalConfiguration.current.screenWidthDp < 350) 2 else 1
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 72.dp).pressable(0.985f, onClick = onClick)
        .semantics(mergeDescendants = true) { contentDescription = "$name, $what, ${l.time}, " + (if (Privacy.hideBalance) "amount hidden" else sum) }, verticalAlignment = Alignment.CenterVertically) {
        Text(l.time, color = c.ink2, style = Look.text(13f), textAlign = TextAlign.End, maxLines = 1, softWrap = false, modifier = Modifier.width(64.dp).clearAndSetSemantics { })
        Spacer(Modifier.width(8.dp))
        Rail(Modifier, up = topLine, down = bottomLine)
        Spacer(Modifier.width(8.dp))
        Box(Modifier.size(44.dp).background(if (into) c.ink else c.chip, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            if (into) LineIcon(LineIcons.MONEY_IN, c.page, size = 16.dp)
            else Text(tileLetters(name), color = c.ink, style = Look.text(15f, FontWeight.SemiBold, Look.fonts.figure), maxLines = 1, modifier = Modifier.clearAndSetSemantics { })
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f).padding(vertical = 8.dp).clearAndSetSemantics { }) {
            Text(name, color = c.ink, style = Look.text(16f, FontWeight.SemiBold, line = 1.3.em), maxLines = lines, overflow = TextOverflow.Ellipsis)
            Text(what, color = c.ink2, style = Look.text(14f), maxLines = lines, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(sum, color = if (into) c.moneyIn else c.ink, style = Look.text(16f, FontWeight.SemiBold), maxLines = 1, softWrap = false, modifier = Modifier.clearAndSetSemantics { })
    }
}

@Composable private fun GapRow(day: String?, words: String?) {
    val c = Look.colors
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 24.dp), verticalAlignment = Alignment.CenterVertically) {
        if (day != null) Text(day, color = c.ink2, style = Look.text(13f, FontWeight.Medium), textAlign = TextAlign.End, maxLines = 1, softWrap = false, modifier = Modifier.width(64.dp))
        else Text(words.orEmpty(), color = c.ink3, style = Look.text(13f), maxLines = 1, softWrap = false, modifier = Modifier.width(64.dp))
        Spacer(Modifier.width(8.dp))
        Rail(Modifier, up = true, down = true, solid = false, dot = false)
    }
}

@Composable private fun EmptyRecent() {
    val c = Look.colors
    Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Today", color = c.ink2, style = Look.text(13f), textAlign = TextAlign.End, modifier = Modifier.width(64.dp))
        Spacer(Modifier.width(8.dp))
        Rail(Modifier, up = false, down = false, hollow = true)
        Spacer(Modifier.width(8.dp))
        Text("Payments you add show here", color = c.ink2, style = Look.text(14f), modifier = Modifier.weight(1f))
    }
}

/** A finished month: how many payments it had, and the way to them. */
@Composable private fun PastMonth(s: AppState, name: String, v: HomeView) {
    val c = Look.colors
    val count = remember(s.rows, s.month) { MonthCycle.range(s.month).let { (a, b) -> s.rows.count { it.date in a..b && isRecentKind(it) } } }
    SectionHeading(name, null) {}
    Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        LineIcon(LineIcons.LIST, c.ink2)
        Spacer(Modifier.width(16.dp))
        Text(when (count) { 0 -> "No payments in this month."; 1 -> "The one payment from this month is in Payments."; else -> "All $count payments from this month are in Payments." }, color = c.ink2, style = Look.text(14f))
    }
    Row(Modifier.fillMaxWidth(), Arrangement.End) {
        Row(Modifier.offset(x = 8.dp).heightIn(min = 48.dp).pressable { s.view = Tab.PAYEES }.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Open Payments", color = c.ink, style = Look.text(14f, FontWeight.SemiBold))
            Spacer(Modifier.width(4.dp))
            LineIcon(LineIcons.RIGHT, c.ink, size = 16.dp)
        }
    }
}
