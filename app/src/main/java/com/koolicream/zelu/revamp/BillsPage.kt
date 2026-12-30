package com.koolicream.zelu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/* Revamp Bills tab (mock "#bills"): focus card, credit-card stack, loans, next 30 days, paid this month. */

private object PhB {
    val Plus by lazy { PhIcon(phVec("PlusT", "M216,56V200a16,16,0,0,1-16,16H56a16,16,0,0,1-16-16V56A16,16,0,0,1,56,40H200A16,16,0,0,1,216,56Z"), phVec("PlusL", "M224,128a8,8,0,0,1-8,8H136v80a8,8,0,0,1-16,0V136H40a8,8,0,0,1,0-16h80V40a8,8,0,0,1,16,0v80h80A8,8,0,0,1,224,128Z")) }
    val Check by lazy { PhIcon(phVec("CheckT", "M232,56V200a16,16,0,0,1-16,16H40a16,16,0,0,1-16-16V56A16,16,0,0,1,40,40H216A16,16,0,0,1,232,56Z"), phVec("CheckL", "M205.66,85.66l-96,96a8,8,0,0,1-11.32,0l-40-40a8,8,0,0,1,11.32-11.32L104,164.69l90.34-90.35a8,8,0,0,1,11.32,11.32Z")) }
    val Chat by lazy { PhIcon(phVec("ChatT", "M224,128A96,96,0,0,1,79.93,211.11h0L42.54,223.58a8,8,0,0,1-10.12-10.12l12.47-37.39h0A96,96,0,1,1,224,128Z"), phVec("ChatL", "M128,24A104,104,0,0,0,36.18,176.88L24.83,210.93a16,16,0,0,0,20.24,20.24l34.05-11.35A104,104,0,1,0,128,24Zm0,192a87.87,87.87,0,0,1-44.06-11.81,8,8,0,0,0-4-1.08,7.85,7.85,0,0,0-2.53.42L40,216,52.47,178.6a8,8,0,0,0-.66-6.54A88,88,0,1,1,128,216Zm40-104a8,8,0,0,1-8,8H96a8,8,0,0,1,0-16h64A8,8,0,0,1,168,112Zm0,32a8,8,0,0,1-8,8H96a8,8,0,0,1,0-16h64A8,8,0,0,1,168,144Z")) }
    val Repeat by lazy { PhIcon(phVec("RepeatT", "M224,64v64a64,64,0,0,1-64,64H32V128A64,64,0,0,1,96,64Z"), phVec("RepeatL", "M24,128A72.08,72.08,0,0,1,96,56H204.69L194.34,45.66a8,8,0,0,1,11.32-11.32l24,24a8,8,0,0,1,0,11.32l-24,24a8,8,0,0,1-11.32-11.32L204.69,72H96a56.06,56.06,0,0,0-56,56,8,8,0,0,1-16,0Zm200-8a8,8,0,0,0-8,8,56.06,56.06,0,0,1-56,56H51.31l10.35-10.34a8,8,0,0,0-11.32-11.32l-24,24a8,8,0,0,0,0,11.32l24,24a8,8,0,0,0,11.32-11.32L51.31,200H160a72.08,72.08,0,0,0,72-72A8,8,0,0,0,224,120Z")) }
}

private val MONTH_FULL = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
private fun isCardAcct(a: String) = a.contains(" CC ") || a.startsWith("CC ") || a.endsWith(" CC")

@Composable private fun Ic(icon: PhIcon, size: Int = 20, tint: Color = ZColor.Ink) = Box(Modifier.size(size.dp)) {
    Icon(icon.tone, null, tint = tint.copy(alpha = 0.2f), modifier = Modifier.size(size.dp)); Icon(icon.line, null, tint = tint, modifier = Modifier.size(size.dp))
}

/** "Due tomorrow", "Overdue · due 18 Dec" … With SMS off, a late bill says it isn't marked paid (Zelu can't know it's late). */
private fun whenText(due: String, today: String, sms: Boolean): String {
    val k = Dates.daysBetween(today, due)
    return when { k < 0 -> (if (sms) "Overdue · due " else "Not marked paid · due ") + prettyDay(due); k == 0 -> "Due today"; k == 1 -> "Due tomorrow"
        k in 2..3 -> "Due in $k days"; else -> "Due " + prettyDay(due) }
}

/** "₹1,640", or the mask when amounts are hidden (Home's eye). */
private fun amt(x: Double) = if (Privacy.hideBalance) Privacy.MASK else money(x)

/** The design's own reds, golds and card on this page: brighter in the dark. */
private val BLate get() = if (ZTheme.dark) Color(0xFFFF6B6B) else Color(0xFFD93C3C)
private val BDue get() = if (ZTheme.dark) Color(0xFFD4B06A) else Color(0xFF9A7429)
/** A colour laid thinly over the card colour, solid, so what is behind never shows through. */
private fun tint(c: Color, a: Float) = c.copy(alpha = a).compositeOver(ZColor.Card)
/** A white card with the design's one faint shadow. Themes with their own card look keep it. */
@Composable private fun Modifier.bCard(shape: androidx.compose.ui.graphics.Shape): Modifier =
    if (ZStyle.soft || ZStyle.puffy || ZStyle.glass) zCard(shape)
    else (if (ZTheme.dark) this else softShadow(shape, Triple(1f, 3f, 0.06f))).clip(shape).background(ZColor.Card)
/** The large card on top: washed with its colour at the design's 150 degrees, under a deep soft shadow. */
private fun Modifier.bWash(c: Color): Modifier = (if (ZTheme.dark) this else softShadow(zRound(28.dp), Triple(2f, 6f, 0.06f), Triple(12f, 32f, 0.08f)))
    .clip(zRound(28.dp)).drawBehind {
        val half = (size.width * 0.5f + size.height * 0.866f) / 2
        val mid = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2); val go = androidx.compose.ui.geometry.Offset(0.5f * half, 0.866f * half)
        drawRect(androidx.compose.ui.graphics.Brush.linearGradient(listOf(tint(c, 0.22f), tint(c, 0.08f)), start = mid - go, end = mid + go))
    }

/** The bank whose logo marks this bill: the card's bank for a card bill, the lender for a loan, none for anything else. */
internal fun billBankLogo(r: Reminder): Int? = when (dueType(r)) { DueType.EMI -> bankLogoRes(r.counterparty.orEmpty()); DueType.CARD -> bankLogoRes(r.account); else -> null }

/** The bill's own icon and colour, from its name: electricity, insurance, gym, rent… as in the design. */
internal fun billLook(r: Reminder): Pair<PhIcon, Color> {
    val n = (r.counterparty.orEmpty() + " " + r.raw).lowercase()
    fun has(vararg w: String) = w.any { Regex("""\b$it""").containsMatchIn(n) }
    return when {
        dueType(r) == DueType.EMI -> if (has("home", "housing")) PhMore.HouseLine to Color(0xFF2F80ED) else PhMore.Bank to Color(0xFF0E6FB0)
        dueType(r) == DueType.CARD -> PhMore.CreditCard to Color(0xFF2F80ED)
        has("electric", "power", "bescom", "msedcl", "mseb", "tneb", "bses", "discom", "energy") -> PhP2.Lightning to Color(0xFFE0A100)
        has("lic", "insur", "policy", "premium", "health") -> PhMore.ShieldCheck to Color(0xFF5A5A5A)
        has("gym", "fitness", "cult", "yoga") -> PhMore.Barbell to Color(0xFF7048E8)
        has("rent", "maintenance", "society", "flat", "apartment") -> PhMore.HouseLine to Color(0xFF7048E8)
        has("gas", "lpg", "cylinder") -> PhMore.GasPump to Color(0xFFE5484D)
        has("water", "milk") -> PhMore.Drop to Color(0xFF1C9BD6)
        has("broadband", "wifi", "fiber", "fibre", "internet") -> PhMore.WifiHigh to Color(0xFF0E6FB0)
        has("mobile", "postpaid", "prepaid", "recharge", "phone") -> PhMore.DeviceMobile to Color(0xFF0A2885)
        has("school", "fee", "tuition", "college") -> PhMore.GraduationCap to Color(0xFF2F9E58)
        has("sip", "mutual", "invest") -> PhMore.TrendUp to Color(0xFF2F9E58)
        r.recurring -> PhMore.ArrowsClockwise to Color(0xFFF08A24)
        else -> PhMore.Receipt to Color(0xFF6B7280)
    }
}

/** A loan's icon and colour from its kind: a house for a home loan, a bank for the rest. */
private fun loanLook(kind: String): Pair<PhIcon, Color> =
    if (kind.contains("home", true) || kind.contains("housing", true)) PhMore.HouseLine to Color(0xFF2F80ED) else PhMore.Bank to Color(0xFF0E6FB0)

private object PhP2 {
    val Lightning by lazy { PhIcon(phVec("BlLightningT", "M96,240l16-80L48,136,160,16,144,96l64,24Z"), phVec("BlLightningL", "M215.79,118.17a8,8,0,0,0-5-5.66L153.18,90.9l14.66-73.33a8,8,0,0,0-13.69-7l-112,120a8,8,0,0,0,3,13l57.63,21.61L88.16,238.43a8,8,0,0,0,13.69,7l112-120A8,8,0,0,0,215.79,118.17ZM109.37,214l10.47-52.38a8,8,0,0,0-5-9.06L62,132.71l84.62-90.66L136.16,94.43a8,8,0,0,0,5,9.06l52.8,19.8Z")) }
}

/**
 * The bill's mark: a brand's own logo (Netflix, Jio, Airtel...) filling its tile with a thin edge; a bank's logo only for a
 * card bill or a loan EMI (a bill paid from HDFC is not HDFC's, and "Karnataka Electricity" is not Karnataka Bank);
 * otherwise the bill's own icon on a tile tinted with its colour. [loan] is the kind of loan ("Home loan") when it is known:
 * a loan then shows the design's house or bank.
 */
@Composable internal fun BillMark(r: Reminder, size: Int = 44, loan: String? = null) {
    val name = r.counterparty.orEmpty()
    val tile = zRound(if (size >= 44) 14.dp else (size * 0.32f).dp)
    val edge = Modifier.border(1.dp, Color(0x14141414), tile)
    if (loan == null) payLogoFor(name)?.let { pay ->
        Box(Modifier.size(size.dp).clip(tile).background(Color.White).then(edge), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Image(painterResource(pay), null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        }
        return
    }
    val t = dueType(r)
    if (loan == null) BrandLogos.forName(name)?.let { BrandTile(it, size.dp, tile); return }
    if (loan == null && (t == DueType.CARD || t == DueType.EMI)) {
        // A loan shows its lender's logo, or the same letter tile as on its Loans card; never the paying account's bank.
        val logo = if (t == DueType.EMI) bankLogoRes(name) else bankLogoRes(r.account)
        if (logo == null && t == DueType.EMI) {
            Box(Modifier.size(size.dp).clip(tile).background(Color(IndianBanks.forAccount(name)?.color ?: 0xFF2F80ED)), contentAlignment = Alignment.Center) {
                Text(name.trim().take(1).uppercase(), color = Color.White, fontSize = (size * 0.4f).sp, fontWeight = FontWeight.SemiBold)
            }
            return
        }
        if (logo != null) {
            Box(Modifier.size(size.dp).clip(tile).background(Color.White).then(edge), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Image(painterResource(logo), null, Modifier.size((size * 0.8f).dp))
            }
            return
        }
    }
    val (icon, c) = if (loan != null) loanLook(loan) else billLook(r)
    Box(Modifier.size(size.dp).clip(tile).background(tint(c, 0.14f)), contentAlignment = Alignment.Center) {
        Box(Modifier.size((size * 0.55f).dp)) {
            Icon(icon.tone, null, tint = c, modifier = Modifier.fillMaxSize()); Icon(icon.line, null, tint = ZColor.Ink, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable private fun Pri(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    Box(modifier.heightIn(min = 48.dp).clip(zRound(24.dp)).background(ZColor.Ink).clickable { onClick() }.padding(horizontal = 20.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
        Text(text, color = ZColor.Paper, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }

// Second buttons are solid soft grey, with no outline, as in the design.
@Composable private fun Sec(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    Box(modifier.heightIn(min = 48.dp).clip(zRound(24.dp)).background(tint(ZColor.Ink, 0.09f)).clickable { onClick() }.padding(horizontal = 20.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
        Text(text, color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }

// A text link, underlined so it reads as something to tap. [h] is the room it takes; the tap area is always at least 48dp.
@Composable private fun LinkBtn(text: String, color: Color = ZColor.Ink, h: Int = 48, line: Boolean = true, onClick: () -> Unit) =
    Box(Modifier.heightIn(min = h.dp).clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null,
        role = androidx.compose.ui.semantics.Role.Button) { onClick() }.padding(start = 4.dp), contentAlignment = Alignment.CenterEnd) {
        Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
            textDecoration = if (line) androidx.compose.ui.text.style.TextDecoration.Underline else null)
    }

@Composable private fun SecHead(t: String) =
    Text(t, color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp, bottom = 12.dp))

// Gold, 4dp, as the design's bars (cards and loans).
@Composable private fun Bar(frac: Float) =
    Box(Modifier.fillMaxWidth().height(4.dp).clip(zRound(2.dp)).background(ZColor.Ink.copy(alpha = 0.08f))) {
        Box(Modifier.fillMaxWidth(frac.coerceIn(0.03f, 1f)).fillMaxHeight().background(InGold))
    }

/** Figures of one width, on top of the page's text style. */
@Composable private fun tnum(gap: androidx.compose.ui.unit.TextUnit = 0.sp, line: androidx.compose.ui.unit.TextUnit = 1.4.em) =
    androidx.compose.material3.LocalTextStyle.current.copy(letterSpacing = gap, lineHeight = line, fontFeatureSettings = "tnum")

/** A thin line between two rows of one card, as in the design. */
@Composable private fun RowLine() = Box(Modifier.fillMaxWidth().height(1.dp).background(ZColor.Ink.copy(alpha = 0.07f)))

/** Is this bill a subscription (an app or a streaming service), by its payee's category. */
private fun isSubscription(r: Reminder): Boolean {
    val n = r.counterparty ?: return false
    val c = Classifier.classify(Txn("s", r.dueDate, 100, Dir.DEBIT, n, null, n, "", ""), emptyList()).category
    // A gym you pay every month counts as one too, as in the design.
    return c == "Subscriptions" || c == "Entertainment" || r.recurring && billLook(r).first === PhMore.Barbell
}

@Composable internal fun BillsPage(s: AppState) {
    val ctx = LocalContext.current
    val today = Dates.today()
    val rows = s.rows
    val sms = s.smsOk
    val state = s.reminderState
    // The same list the old Dues page shows: SMS bills + plan items + loan EMIs + spotted repeats.
    val all = remember(s.reminders, rows) { scheduledDues(ctx, s.reminders, rows, today).map { r -> shownAmount(r, rows).let { if (it != r.amount) r.copy(amount = it) else r } } }
    val autoSet = remember(all, rows) { autoSettledReminders(all, rows) }
    val letGo = Dates.shiftDays(today, -30)
    // Paid: ticked by you, or matched to a payment. A bill more than 30 days overdue only leaves the open list; it is
    // never counted or shown as paid ("marked by you") when nobody paid or marked it.
    fun paid(r: Reminder) = state[r.id] ?: (r.id in autoSet || r.done)
    fun settled(r: Reminder) = paid(r) || (state[r.id] == null && r.dueDate < letGo)
    // Settled by the app: matched to a payment, with no tick of yours on it (a stored bill's "done" is that match).
    fun bySms(r: Reminder) = state[r.id] == null && (r.id in autoSet || r.done)
    // The loan EMIs a bill row can say "3 of 240 paid" for.
    val loanTerms = remember(rows) { findLoans(ctx, rows).keys.minus(LoanExtras.notLoans(ctx)).associateWith { LoanBook.get(ctx, it) } }
    val linkedLoans = remember(rows) { LoanExtras.mandateLinks(ctx).values.toSet() }
    fun isLoan(r: Reminder) = dueType(r) == DueType.EMI || r.counterparty in loanTerms
    // "Home loan" for a loan whose details you typed.
    fun loanKind(r: Reminder): String? = if (isLoan(r)) loanTerms[r.counterparty]?.type?.takeIf { it.isNotBlank() } ?: "Loan" else null
    fun loanTitle(r: Reminder): String? = loanTerms[r.counterparty]?.type?.takeIf { it.isNotBlank() }?.let { "$it EMI" }
    var mandates by remember { mutableStateOf<List<Mandate>>(emptyList()) }
    LaunchedEffect(s.reminders) { mandates = withContext(Dispatchers.IO) { Storage.loadMandates(ctx) } }
    // An autopay pays this bill when it has the bill's name, and the bill repeats or is for the same amount. A loan's EMI
    // is on autopay when you linked its autopay to the loan.
    fun autopay(r: Reminder): Boolean {
        val n = r.counterparty ?: return false
        if (isLoan(r)) return n in linkedLoans
        return mandates.any { (it.status == "active" || it.status == "scheduled") && it.merchant.isNotBlank() &&
            (r.recurring && n.equals(it.merchant, true) || it.amount == r.amount && (n.equals(it.merchant, true) || n.startsWith(it.merchant + " ", true))) }
    }
    fun mark(r: Reminder) { s.markReminder(r.id, true); DuesUndo.show(dueName(r) + " marked paid") { s.markReminder(r.id, false) } }
    var payFor by remember { mutableStateOf<Reminder?>(null) }
    var picking by remember { mutableStateOf(false) }
    var openBill by remember { mutableStateOf<Reminder?>(null) }
    // The same SMS request Home, Payments and Insights make: once allowed, the messages are read straight away.
    val askSms = rememberSmsAsk(s)
    fun emiProgress(r: Reminder): String? {
        if (!isLoan(r)) return null
        val name = r.counterparty.orEmpty().lowercase()
        val t = loanTerms.entries.firstOrNull { (k, _) -> name.contains(k.lowercase().take(6)) }?.value ?: return null
        val n = (LoanBook.monthsBetween(t.startMonth, Dates.todayMonth()) + 1).coerceIn(0, t.months)
        return if (t.months > 0) "$n of ${t.months} paid" else null
    }
    val save: (String, Double, String, String) -> Unit = { n, a, d, every -> s.scope.launch {
        withContext(Dispatchers.IO) { Storage.addManualReminder(s.context, n, a, d, every != "once", every) }
        s.reminders = withContext(Dispatchers.IO) { Storage.loadReminders(s.context) } } }

    // The design's letters sit a touch further apart than the app's usual ones in small text. Large text sets its own.
    androidx.compose.material3.ProvideTextStyle(androidx.compose.material3.LocalTextStyle.current.copy(letterSpacing = 0.013.em, lineHeightStyle = MidLine)) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Bills", color = ZColor.Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp, modifier = Modifier.weight(1f))
            // + opens the same bill picker as the first day: groups, search, and the add sheet with how often it repeats.
            Box(Modifier.size(40.dp).bCard(CircleShape).clickable { picking = true }.buttonLabel("Add bill"), contentAlignment = Alignment.Center) { Ic(PhB.Plus, 22) }
        }
        Spacer(Modifier.height(8.dp))
        PeriodPicker(s)
        Spacer(Modifier.height(16.dp))
        val range = Period.isRange(s.period)
        val months = Period.months(s.period, s.month)

        val manual = all.filter { it.source == "manual" }
        // Back leaves the bill picker, not Bills.
        androidx.activity.compose.BackHandler(picking) { picking = false }
        if (picking || (!sms && all.isEmpty())) {
            BillPicker(s, manual.groupBy { dueName(it) }.map { (_, l) -> l.minBy { it.dueDate } },
                onSave = save, onAskSms = if (sms) null else ({ askSms() }),
                onDone = if (picking && all.isNotEmpty()) ({ picking = false }) else null)
        }
        else if (all.isEmpty()) { EmptyBills { picking = true } }
        // A past month, or a range of months: what was paid in them.
        else if (range || s.month != Dates.todayMonth()) PastMonth(all.filter { it.dueDate.take(7) in months && it.dueDate <= today }, ::paid, ::bySms, rows,
            if (range) Period.title(s.period, s.month) else Dates.monthLong(s.month), ::loanTitle, ::loanKind)
        else {
            val open = all.filter { !settled(it) }.sortedBy { it.dueDate }
            // Late bills and the ones due by the 3rd day from today: what you need to pay now.
            val soon = open.filter { Dates.daysBetween(today, it.dueDate) <= 3 }
            val late = open.filter { Dates.daysBetween(today, it.dueDate) < 0 }
            val focus = late.firstOrNull() ?: soon.firstOrNull()
            Text(androidx.compose.ui.text.buildAnnotatedString {
                pushStyle(androidx.compose.ui.text.SpanStyle(color = ZColor.Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = ZStyle.num, letterSpacing = 0.sp, fontFeatureSettings = "tnum"))
                append(amt(soon.sumOf { it.amount })); pop()
                append(" due in the next 3 days · " + plural(soon.size, "bill", "bills"))
            }, color = RevMuted, fontSize = 14.sp, lineHeight = 28.sp, modifier = Modifier.padding(horizontal = 4.dp))
            Spacer(Modifier.height(12.dp))
            if (focus != null) FocusCard(focus, loanTitle(focus), loanKind(focus), today, sms, onOpen = { openBill = focus }, onPay = { payFor = focus }, onMark = { mark(focus) })
            else AllCaught(open.firstOrNull())
            Spacer(Modifier.height(16.dp))
            if (!sms) SmsNudge { askSms() }

            CardsSection(s, open, today, sms, onOpen = { openBill = it }, onMark = ::mark)
            LoansSection(rows, mandates) { s.open(Page.Loans) }

            // Late bills (all but the one in the top card) under their own heading, not among the next 30 days.
            val lateRest = late.filter { it != focus }
            if (lateRest.isNotEmpty()) {
                SecHead(if (sms) "Overdue" else "Not marked paid")
                Column(Modifier.fillMaxWidth().padding(bottom = 16.dp).bCard(zRound(20.dp))) {
                    lateRest.forEachIndexed { i, r -> key(r.id) { if (i > 0) RowLine(); BillRow(r, loanTitle(r), loanKind(r), today, sms, autopay(r), isSubscription(r), emiProgress(r), onOpen = { openBill = r }, onMark = { mark(r) }) } }
                }
            }
            // Next 30 days: card bills sit with their card above.
            val next = open.filter { it != focus && it !in lateRest && dueType(it) != DueType.CARD && it.dueDate <= Dates.shiftDays(today, 30) }
            if (next.isNotEmpty()) {
                SecHead("Next 30 days")
                val groups = next.groupBy { it.dueDate }.entries.toList()
                groups.forEachIndexed { gi, (d, list) ->
                    val k = Dates.daysBetween(today, d)
                    // A timeline: an ink dot for each day on a thin line running down the left, the day's bills set in beside it.
                    // The line runs on to the next day's dot, with no gap at the card's end.
                    Box(Modifier.fillMaxWidth()) {
                        if (gi < groups.size - 1) Box(Modifier.matchParentSize().padding(start = 5.dp, top = 22.dp)) {
                            Box(Modifier.width(2.dp).fillMaxHeight().background(ZColor.Ink.copy(alpha = 0.08f)))
                        }
                        Column(Modifier.fillMaxWidth().padding(start = 20.dp, bottom = 16.dp)) {
                            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text((if (k == 0) "Today, " else if (k == 1) "Tomorrow, " else "") + prettyDay(d), color = ZColor.Ink, fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text(amt(list.sumOf { it.amount }), color = RevMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                            Column(Modifier.fillMaxWidth().bCard(zRound(20.dp))) {
                                list.forEachIndexed { i, r -> key(r.id) { if (i > 0) RowLine(); BillRow(r, loanTitle(r), loanKind(r), today, sms, autopay(r), isSubscription(r), emiProgress(r), onOpen = { openBill = r }, onMark = { mark(r) }) } }
                            }
                        }
                        Box(Modifier.padding(top = 4.dp).size(12.dp).clip(CircleShape).background(ZColor.Ink))
                    }
                }
                if (sms) Text("Swipe left to mark a bill paid yourself", color = RevMuted, fontSize = 12.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp))
            }

            PaidFold(all.filter { paid(it) && it.dueDate.startsWith(s.month) }, sms, ::bySms, rows, ::loanTitle, ::loanKind)

            // Bills a month: what's due this month + the loans' EMIs, and the subscriptions among them. Taps open the list.
            val month = all.filter { it.dueDate.startsWith(s.month) }
            val emis = month.filter { isLoan(it) }.sumOf { it.amount }
            val bills = month.sumOf { it.amount } - emis
            val subs = month.filter { isSubscription(it) }
            var listOpen by remember { mutableStateOf(false) }
            if (month.isNotEmpty()) Column(Modifier.fillMaxWidth().clip(zRound(20.dp)).background(ZColor.Card)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable { listOpen = !listOpen }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(amt(bills + emis) + " a month in bills", color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(amt(bills) + " bills" + (if (emis > 0) " + " + amt(emis) + " loan EMIs" else "") +
                            (if (subs.isNotEmpty()) " · " + plural(subs.size, "subscription", "subscriptions") + " " + amt(subs.sumOf { it.amount }) else ""),
                            color = RevMuted, fontSize = 13.sp)
                    }
                    Box(Modifier.graphicsLayer { rotationZ = if (listOpen) 90f else 0f }) { Ic(PhMore.CaretRight, 18, RevMuted) }
                }
                if (listOpen) month.sortedBy { it.dueDate }.forEach { r ->
                    RowLine()
                    Row(Modifier.fillMaxWidth().clickable { openBill = r }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        BillMark(r, 36, loanKind(r))
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(loanTitle(r) ?: dueName(r), color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text((if (paid(r)) "Paid · " else "") + "due " + prettyDay(r.dueDate), color = RevMuted, fontSize = 13.sp)
                        }
                        Text(amt(r.amount), color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = ZStyle.num)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    }
    payFor?.let { r -> PayAppsSheet(r.amount, loanTitle(r) ?: dueName(r), onMark = { mark(r) }) { payFor = null } }
    openBill?.let { r -> BillSheet(r, loanTitle(r), loanKind(r), paid(r), autopay(r), emiProgress(r), today, sms,
        onPay = { openBill = null; payFor = r }, onMark = { mark(r); openBill = null },
        onUnmark = { s.markReminder(r.id, false); openBill = null },
        onDelete = if (r.source == "manual") ({ s.scope.launch {
            withContext(Dispatchers.IO) { Storage.removeManualReminder(s.context, r.id) }
            s.reminders = withContext(Dispatchers.IO) { Storage.loadReminders(s.context) } }; openBill = null }) else null,
        onClose = { openBill = null }) }
}

@Composable private fun key(k: Any, content: @Composable () -> Unit) = androidx.compose.runtime.key(k) { content() }

@Composable private fun EmptyBills(onAdd: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 48.dp, start = 24.dp, end = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(64.dp).clip(zRound(20.dp)).background(tint(InGold, 0.14f)), contentAlignment = Alignment.Center) {
            Icon(PhB.Repeat.tone, null, tint = InGold, modifier = Modifier.size(35.dp)); Icon(PhB.Repeat.line, null, tint = ZColor.Ink, modifier = Modifier.size(35.dp))
        }
        Text("No bills yet", color = ZColor.Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp))
        Text("Add rent, phone, cards and subscriptions. Zelu will remind you before each one is due.", color = RevMuted, fontSize = 14.sp, lineHeight = 21.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 8.dp, bottom = 20.dp))
        Pri("Add a bill", onClick = onAdd)
    }
}

/** No bill in the next 3 days: a green-tinted card with a big tick. */
@Composable private fun AllCaught(next: Reminder?) {
    val green = Color(0xFF2F9E58)
    Column(Modifier.fillMaxWidth().bWash(green).padding(20.dp)) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(green.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) { Ic(PhB.Check, 26, green) }
        Text("All caught up", color = ZColor.Ink, fontSize = 16.sp, letterSpacing = 0.004.em, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 24.dp))
        Text("Next: " + (next?.let { dueName(it) + ", " + prettyDay(it.dueDate) } ?: "nothing due"), color = RevMuted, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

/** The bill to pay first. Tapping the card opens the bill, where Mark paid is. */
@Composable private fun FocusCard(r: Reminder, title: String?, loan: String?, today: String, sms: Boolean, onOpen: () -> Unit, onPay: () -> Unit, onMark: () -> Unit) {
    val k = Dates.daysBetween(today, r.dueDate)
    var notYet by remember(r.id) { mutableStateOf(false) }
    val ask = k < 0 && !sms && !notYet
    val c = (if (loan != null) loanLook(loan) else billLook(r)).second
    val name = title ?: dueName(r)
    // Fades in and rises 12dp when Bills opens; still when motion is reduced.
    val still = rememberReduceMotion()
    val rise = remember(r.id) { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(r.id) { if (!still) rise.animateTo(1f, tween(400, easing = ZEaseOut)) }
    Column(Modifier.fillMaxWidth().graphicsLayer { alpha = rise.value; translationY = (1f - rise.value) * 12.dp.toPx(); scaleX = 0.98f + 0.02f * rise.value; scaleY = scaleX }
        .bWash(c).clickable { onOpen() }.padding(20.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            BillMark(r, 48, loan)
            Spacer(Modifier.weight(1f))
            val late = k < 0
            // A small pill in the card colour: gold text when due, red when late.
            Text(if (ask) "Due " + prettyDay(r.dueDate) else if (late) "Overdue · " + plural(-k, "day", "days") else whenText(r.dueDate, today, sms),
                color = if (late) BLate else BDue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(zRound(12.dp)).background(if (ZTheme.dark) Color(0xFF141414) else ZColor.Card).padding(horizontal = 10.dp, vertical = 4.dp))
        }
        Text(if (ask) "Did you pay $name?" else name, color = ZColor.Ink, fontSize = 16.sp, letterSpacing = 0.004.em, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 24.dp))
        FitText(amt(r.amount), ZColor.Ink, 40.sp, fontWeight = FontWeight.SemiBold, style = tnum((-1.2).sp, 56.sp))
        // The first button takes what it needs; the second wraps to two lines rather than losing letters.
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (ask) { Pri("Yes, it's paid", Modifier.weight(1.2f), onMark); Sec("Not yet", Modifier.weight(1f)) { notYet = true } }
            // With SMS on, one wide Pay button. A bill paid in cash is marked paid from the bill itself: tap the card.
            else { Pri("Pay " + amt(r.amount), Modifier.weight(1.4f), onPay); if (!sms) Sec("Mark paid", Modifier.weight(1f), onMark) }
        }
        if (sms) Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            // One line, as in the design, shrinking a little if it must; with large text it wraps instead.
            Ic(PhB.Chat, 16, RevMuted)
            if (LocalDensity.current.fontScale > 1.15f) Text("We'll tick it off when the bank SMS arrives", color = RevMuted, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
            else FitText("We'll tick it off when the bank SMS arrives", RevMuted, 13.sp, Modifier.padding(start = 6.dp), style = androidx.compose.material3.LocalTextStyle.current, minScale = 0.8f)
        }
    }
}

@Composable private fun SmsNudge(onAllow: () -> Unit) {
    // A thin gold edge and a dark-gold icon, as the design's notice. Allow asks with the normal permission box.
    Row(Modifier.fillMaxWidth().padding(bottom = 16.dp).clip(zRound(20.dp)).background(ZColor.Card).border(1.dp, InGold.copy(alpha = 0.4f), zRound(20.dp)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Ic(PhB.Chat, 28, Color(0xFF9A7429))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text("Bills won't tick off by themselves", color = ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("Allow SMS reading and Zelu marks a bill paid when the bank SMS arrives. Nothing leaves your phone.", color = RevMuted, fontSize = 12.sp, lineHeight = 19.6.sp)
        }
        Box(Modifier.heightIn(min = 40.dp).clip(zRound(20.dp)).background(tint(ZColor.Ink, 0.09f)).clickable { onAllow() }.padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center) { Text("Allow", color = ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
    }
}

/** One bill. Swipe left to mark paid (SMS on); a Mark paid link instead when SMS is off. Tap opens the bill. */
@Composable private fun BillRow(r: Reminder, title: String?, loan: String?, today: String, sms: Boolean, autopay: Boolean, sub: Boolean, progress: String?, onOpen: () -> Unit, onMark: () -> Unit) {
    val scope = rememberCoroutineScope()
    val x = remember { Animatable(0f) }
    val done by androidx.compose.runtime.rememberUpdatedState(onMark)
    val density = LocalDensity.current
    val arm = with(density) { 90.dp.toPx() }
    val k = Dates.daysBetween(today, r.dueDate)
    val emi = loan != null
    // One line each, as in the design; two with large text, so nothing is lost.
    val lines = if (density.fontScale > 1.15f) 2 else 1
    // Square edges: the card around the rows rounds the corners, so no green shows between two rows.
    Box(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
        customActions = listOf(androidx.compose.ui.semantics.CustomAccessibilityAction("Mark paid") { onMark(); true })
    }) {
        // The green behind is only for the swipe; a screen reader never reads "Paid" for a bill that isn't.
        if (sms && x.value < 0f) Row(Modifier.matchParentSize().clearAndSetSemantics {}
            .background(tint(Color(0xFF2F9E58), if (x.value < -arm) 1f else 0.75f)).padding(end = 20.dp),
            horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Ic(PhB.Check, 18, Color.White); Text(" Paid", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        Row(Modifier.fillMaxWidth().graphicsLayer { translationX = x.value }.background(ZColor.Card).clickable { onOpen() }
            .then(if (sms) Modifier.pointerInput(r.id) {
                // A swipe the page takes over (a scroll, a call) slides the row back, so it never stays halfway.
                detectHorizontalDragGestures(onDragCancel = { scope.launch { x.animateTo(0f, tween(200)) } }, onDragEnd = { scope.launch {
                    if (x.value < -arm) { x.animateTo(-size.width * 1.1f, tween(200)); done(); kotlinx.coroutines.delay(400); x.snapTo(0f) } else x.animateTo(0f, tween(200)) } }) { c, dx ->
                    c.consume(); scope.launch { x.snapTo((x.value + dx).coerceAtMost(0f)) } }
            } else Modifier).heightIn(min = 64.dp).padding(horizontal = if (lines == 2) 10.dp else 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            // Large text takes some room from the icon and the gaps, so names don't break in the middle.
            BillMark(r, if (lines == 2) 36 else 44, loan)
            Column(Modifier.weight(1f).padding(horizontal = if (lines == 2) 8.dp else 12.dp)) {
                val name = title ?: dueName(r)
                // One long word shrinks a little with large text; it is never split in two.
                if (lines == 2 && ' ' !in name) FitText(name, ZColor.Ink, 15.sp, fontWeight = FontWeight.SemiBold, style = androidx.compose.material3.LocalTextStyle.current, minScale = 0.7f)
                else Text(name, color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = lines, overflow = TextOverflow.Ellipsis)
                Text(whenText(r.dueDate, today, sms) + (r.minAmount?.let { " · min " + amt(it) } ?: "") + (progress?.let { " · $it" } ?: ""),
                    color = if (k < 0) BLate else if (k <= 3) BDue else RevMuted, fontSize = 13.sp,
                    fontWeight = if (k < 0) FontWeight.SemiBold else FontWeight.Normal, maxLines = lines, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(amt(r.amount), color = ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = ZStyle.num, maxLines = 1, style = tnum())
                if (!sms && !autopay) LinkBtn("Mark paid", h = 32) { onMark() }
                else if (emi && autopay) Text("EMI · autopay", color = RevMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                else if (autopay) Row(verticalAlignment = Alignment.CenterVertically) { Ic(PhMore.ArrowsClockwise, 12, RevMuted); Spacer(Modifier.width(3.dp))
                    Text("Autopay", color = RevMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                else if (emi) Text("EMI", color = RevMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                else if (sub) Text("Subscription", color = RevMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** A bill's own page, as a sheet: amount, when, how it repeats, and Pay, Mark paid, or (for one you added) Remove. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable private fun BillSheet(r: Reminder, title: String?, loan: String?, paid: Boolean, autopay: Boolean, progress: String?, today: String, sms: Boolean,
                                  onPay: () -> Unit, onMark: () -> Unit, onUnmark: () -> Unit, onDelete: (() -> Unit)?, onClose: () -> Unit) {
    ZSheet(onClose, color = ZColor.Paper) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BillMark(r, 48, loan)
                Text(title ?: dueName(r), color = ZColor.Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp).weight(1f), maxLines = 2)
            }
            FitText(amt(r.amount), ZColor.Ink, 40.sp, Modifier.padding(top = 16.dp), fontWeight = FontWeight.SemiBold, style = tnum((-1.2).sp, 56.sp))
            Column(Modifier.fillMaxWidth().padding(top = 16.dp).bCard(zRound(20.dp))) {
                @Composable fun Line(k: String, v: String) = Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(k, color = RevMuted, fontSize = 14.sp, modifier = Modifier.weight(1f)); Text(v, color = ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Line("Due", if (paid) prettyDay(r.dueDate) else whenText(r.dueDate, today, sms))
                RowLine(); Line("Repeats", when { r.raw.endsWith("every week") -> "Every week"; r.raw.endsWith("every year") -> "Every year"; r.recurring -> "Every month"; else -> "Once" })
                if (autopay) { RowLine(); Line("Paid by", "Autopay") }
                progress?.let { RowLine(); Line("Loan", it) }
                r.minAmount?.let { RowLine(); Line("Minimum due", amt(it)) }
                RowLine(); Line("Remind me", "The day before")
            }
            Spacer(Modifier.height(16.dp))
            if (paid) Sec("Not paid after all", Modifier.fillMaxWidth(), onUnmark)
            else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Pri("Pay " + amt(r.amount), Modifier.weight(1.4f), onPay); Sec("Mark paid", Modifier.weight(1f), onMark) }
            if (onDelete != null) Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) { LinkBtn("Remove this bill", BLate, onClick = onDelete) }
        }
    }
}

/** The stack's step between cards grows with the phone's text size, so the back card's name isn't cut by the card in front. */
@Composable internal fun stackStep(): Int = (STEP * androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceIn(1f, 1.3f)).toInt()

/** Credit cards only, as the wallet's stack: tap the back card and it slides out right, then drops to the front. */
@Composable private fun CardsSection(s: AppState, open: List<Reminder>, today: String, sms: Boolean, onOpen: (Reminder) -> Unit, onMark: (Reminder) -> Unit) {
    val ctx = LocalContext.current
    val cards = remember(open, s.rows, s.limits, s.cardNetworks) { walletCards(ctx, s, open, today) }
    if (cards.isEmpty()) return
    fun dueOf(w: WalletCard) = open.firstOrNull { dueType(it) == DueType.CARD && it.account.takeLast(4) == w.account.takeLast(4) }
    SecHead("Credit cards")
    val scope = rememberCoroutineScope()
    val still = rememberReduceMotion()
    val density = LocalDensity.current
    val n = cards.size
    val step = stackStep()
    // Kept by card, not by place in the list: marking a bill paid re-sorts the cards, and the front one must stay in front.
    val ids = cards.map { it.account }.sorted()
    val order = remember(ids) { mutableStateListOf<String>().apply { addAll(cards.map { it.account }.reversed()) } }
    val xs = remember(ids) { ids.associateWith { Animatable(0f) } }
    var lifted by remember { mutableStateOf("") }
    val shineKeys = remember(ids) { mutableStateMapOf<String, Int>() }
    val shineDelay = remember(ids) { mutableStateMapOf<String, Int>() }
    fun shine(i: String, d: Int) { shineDelay[i] = d; shineKeys[i] = (shineKeys[i] ?: 0) + 1 }
    // The front card catches the light once, 0.3 seconds after Bills opens.
    LaunchedEffect(ids) { shine(order.last(), 300) }
    val away = with(density) { 330.dp.toPx() }
    Box(Modifier.fillMaxWidth().height(((n - 1) * step + CARD_H).dp)) {
        order.forEachIndexed { p, i -> androidx.compose.runtime.key(i) {
            val front = p == n - 1
            val x = xs.getValue(i)
            val y by animateDpAsState((p * step).dp, tween(if (still) 0 else 300, easing = ZEaseOut), label = "by$i")
            Box(Modifier.zIndex(if (lifted == i) 50f else p.toFloat()).offset(y = y)
                .graphicsLayer { translationX = x.value; rotationZ = x.value / away * 6f }
                .pointerInput(i, front) { detectTapGestures {
                    if (front) s.open(Page.Card(i))
                    else scope.launch {
                        // The other cards wait where they are until this one has slid clear of the stack.
                        lifted = i
                        x.animateTo(away, tween(if (still) 0 else 280, easing = ZEaseOut))
                        order.remove(i); order.add(i)
                        shine(i, 200)
                        x.animateTo(0f, tween(if (still) 0 else 300, easing = ZEaseOut))
                        if (lifted == i) lifted = ""
                    }
                } }) {
                val card = cards.first { it.account == i }
                WalletCardFace(card, FINISHES[card.finish % FINISHES.size], 0.3f, 0.2f, shineKeys[i] ?: 0, shineDelay[i] ?: 0, Privacy.hideBalance, still)
            }
        } }
    }
    // The front card's line: gold when its bill is due, red when it is late. Tapping it opens the bill (Pay, Mark paid).
    val c = cards.first { it.account == order.last() }
    val due = dueOf(c)
    val lateCard = due != null && due.dueDate < today
    Row(Modifier.fillMaxWidth().padding(top = 16.dp, start = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(c.bank.removeSuffix(" Bank") + " ··" + c.last4 + " · " + (due?.let { whenText(it.dueDate, today, sms) + (it.minAmount?.let { m -> " · min " + amt(m) } ?: "") } ?: "Nothing due"),
            color = if (lateCard) BLate else if (due != null) BDue else RevMuted, fontSize = 13.sp,
            fontWeight = if (due != null) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f).then(if (due != null) Modifier.clickable { onOpen(due) } else Modifier))
        if (due != null && !sms) LinkBtn("Mark paid", h = 32) { onMark(due) }
    }
    val lim = c.limit; val used = c.used
    if (lim != null && used != null && lim > 0) Box(Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp)) { Bar((used / lim).toFloat()) }
    val avail = s.limits[c.account]?.let { it.first - Analytics.cardUsedSince(s.rows, c.account, it) }
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 24.dp).heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically) {
        // The limit, as Linked accounts knows it: the total when the bank sent it, else what's still free on the card.
        Text(if (lim != null && used != null) amt(used) + " of " + amt(lim) + " used" else if (avail != null) amt(avail) + " available" else "Limit not known yet",
            color = RevMuted, fontSize = 13.sp, modifier = Modifier.weight(1f))
        LinkBtn("Open card", RevMuted, 32, line = false) { s.open(Page.Card(c.account)) }
    }
}

/** The next EMI date: the last EMI's day of the month, moved on a month at a time to today or later, kept inside short months. */
private fun nextEmiDate(last: String, today: String): String {
    val day = last.substring(8, 10).toInt()
    var ym = Dates.shiftMonth(last.take(7), 1)
    fun on(m: String) = m + "-" + minOf(day, Dates.daysInMonth(m)).toString().padStart(2, '0')
    var g = 0
    while (on(ym) < today && g++ < 120) ym = Dates.shiftMonth(ym, 1)
    return on(ym)
}

@Composable private fun LoansSection(rows: List<Row>, mandates: List<Mandate>, onOpen: () -> Unit) {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val today = Dates.today()
    val loans = remember(rows) {
        val closed = Storage.closedLoans(ctx); val not = LoanExtras.notLoans(ctx)
        findLoans(ctx, rows).filterKeys { it !in closed && it !in not }.entries
            .filter { (_, rs) -> rs.any { it.direction == Dir.DEBIT } }
            // The EMI that comes next is first.
            .sortedBy { e -> nextEmiDate(e.value.filter { it.direction == Dir.DEBIT }.maxOf { it.date }, today) }
    }
    if (loans.isEmpty()) return
    val linked = remember(mandates) { LoanExtras.mandateLinks(ctx).values.toSet() }
    SecHead("Loans")
    // Side by side, 72% wide each, swiped sideways to the screen's edges and resting on a card, as in the design. Each opens the loans page.
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    val w = ((androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp - 40) * 0.72f).dp
    // Every card as tall as the text needs, so one with a bar and one without line up.
    val tall = (142 + 40 * density.fontScale).dp
    androidx.compose.foundation.lazy.LazyRow(Modifier.layout { m, c ->
            val extra = 16.dp.roundToPx()
            val pl = m.measure(c.copy(minWidth = c.maxWidth + 2 * extra, maxWidth = c.maxWidth + 2 * extra))
            layout(c.maxWidth, pl.height) { pl.place(-extra, 0) }
        }, state = list, contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
        flingBehavior = androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior(list)) {
        items(loans.size, key = { loans[it].key }) { li ->
            val (name, rs) = loans[li]
            val debits = rs.filter { it.direction == Dir.DEBIT }.sortedByDescending { it.date }
            val emi = debits.take(3).map { it.amount }.sorted().let { it[it.size / 2] }
            val next = nextEmiDate(debits.first().date, today)
            val t = LoanBook.get(ctx, name)
            val paid = t?.let { (LoanBook.monthsBetween(it.startMonth, Dates.todayMonth()) + 1).coerceIn(0, it.months) }
            val first = name.trim().split(" ").first()
            // The lender under the kind of loan; "Loan" again is no lender, so then it says where Zelu found it.
            val lender = t?.lender?.takeIf { it.isNotBlank() } ?: if (first.equals("loan", true)) "From your EMI SMS" else fullBankName(niceName(first))
            val kind = t?.type?.takeIf { it.isNotBlank() }
            Column(Modifier.width(w).heightIn(min = tall).bCard(zRound(20.dp)).clickable { onOpen() }.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // The lender's letter on a pale tile, in the same colour as the loan's EMI in Next 30 days.
                    val tone = loanLook(kind ?: "").second
                    Box(Modifier.size(40.dp).clip(zRound(12.dp)).background(tint(tone, 0.14f)), contentAlignment = Alignment.Center) {
                        Text((if (first.equals("loan", true)) "L" else lender.trim().take(1)).uppercase(), color = tone, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        // The kind of loan on top, the lender under it (never the same name twice).
                        Text(kind ?: ("Loan ··" + name.filter { it.isDigit() }.takeLast(4)).removeSuffix(" ··"), color = ZColor.Ink, fontSize = 15.sp,
                            fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(lender, color = RevMuted, fontSize = 12.sp, lineHeight = 19.6.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Text("EMI next " + prettyDay(next), color = RevMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 18.dp))
                FitText(amt(emi), ZColor.Ink, 24.sp, Modifier.padding(top = 2.dp), FontWeight.SemiBold,
                    tnum((-0.48).sp, 33.6.sp))
                if (t != null && paid != null && t.months > 0) { Spacer(Modifier.height(12.dp)); Bar(paid.toFloat() / t.months) }
                Text((if (t != null && paid != null) "$paid of ${t.months} paid" else plural(debits.size, "EMI", "EMIs") + " seen") + (if (name in linked) " · autopay" else ""),
                    color = RevMuted.copy(alpha = 0.8f), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

/** The day a bill was paid: the payment the app matched it to, when there is one. */
private fun paidOn(r: Reminder, rows: List<Row>): String? = Reconcile.paidBy(r, rows)?.date
    ?: rows.firstOrNull { it.direction == Dir.DEBIT && Reconcile.paysBill(r, it) && it.date >= Dates.shiftDays(r.dueDate, -25) }?.date

@Composable private fun PaidRow(r: Reminder, how: String, rows: List<Row>, title: String?, loan: String?) =
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 14.dp, vertical = 12.dp).graphicsLayer { alpha = 0.85f }, verticalAlignment = Alignment.CenterVertically) {
        BillMark(r, 36, loan)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title ?: dueName(r), color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text((paidOn(r, rows)?.let { "Paid " + prettyDay(it) } ?: "Paid") + " · " + how, color = RevMuted, fontSize = 13.sp)
        }
        Text(amt(r.amount), color = ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = ZStyle.num, style = tnum())
    }

@Composable private fun PaidFold(paid: List<Reminder>, sms: Boolean, bySms: (Reminder) -> Boolean, rows: List<Row>, title: (Reminder) -> String?, loan: (Reminder) -> String?) {
    if (paid.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    val turn by androidx.compose.animation.core.animateFloatAsState(if (open) 90f else 0f, tween(200), label = "paidCaret")
    val nSms = paid.count(bySms)
    // A white 52dp card that opens into the list under it.
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(zRound(20.dp)).background(ZColor.Card)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { open = !open }.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(24.dp).clip(CircleShape).background(Color(0xFF2F9E58).copy(alpha = 0.18f)), contentAlignment = Alignment.Center) { Ic(PhB.Check, 14, Color(0xFF2F9E58)) }
            Text(androidx.compose.ui.text.buildAnnotatedString {
                append("${paid.size} paid · ${amt(paid.sumOf { it.amount })}")
                if (sms && nSms > 0) { pushStyle(androidx.compose.ui.text.SpanStyle(color = RevMuted, fontWeight = FontWeight.Medium)); append(" · $nSms from SMS"); pop() }
            }, color = ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 10.dp).weight(1f))
            Box(Modifier.graphicsLayer { rotationZ = turn }) { Ic(PhMore.CaretRight, 18) }
        }
        if (open) paid.sortedByDescending { it.dueDate }.forEach { RowLine(); PaidRow(it, if (bySms(it)) "from SMS" else "marked by you", rows, title(it), loan(it)) }
    }
}

/** A past month, or a range of months: what was paid, read only. */
@Composable private fun PastMonth(list: List<Reminder>, settled: (Reminder) -> Boolean, bySms: (Reminder) -> Boolean, rows: List<Row>, label: String,
                                 title: (Reminder) -> String?, loan: (Reminder) -> String?) {
    val paid = list.filter(settled)
    val left = list.size - paid.size
    if (list.isEmpty()) {
        Column(Modifier.fillMaxWidth().padding(top = 48.dp, start = 24.dp, end = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("No bills in $label", color = ZColor.Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text("Bills you add, and ones Zelu finds in SMS, show here for the months they're due.", color = RevMuted, fontSize = 14.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        }
        return
    }
    Column(Modifier.fillMaxWidth().clip(zRound(24.dp)).background(ZColor.Card).padding(16.dp)) {
        Text("Paid in $label", color = RevMuted, fontSize = 13.sp)
        Text(amt(paid.sumOf { it.amount }), color = ZColor.Ink, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.9).sp, fontFamily = ZStyle.num)
        Text(plural(paid.size, "bill", "bills") + if (left > 0) " · $left not marked paid" else " · all paid",
            color = if (left > 0) RevMuted else Color(0xFF2F9E58), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
    if (paid.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(top = 16.dp).bCard(zRound(20.dp))) {
        paid.sortedBy { it.dueDate }.forEachIndexed { i, r -> if (i > 0) RowLine(); PaidRow(r, if (bySms(r)) "from SMS" else "marked by you", rows, title(r), loan(r)) }
    }
}

/** "HDFC Bank", "Axis Bank", "SBI Card": a bank's name as written, never in capitals unless it is initials. */
internal fun bankLine(code: String): String {
    val n = fullBankName(niceName(code))
    val fixed = if (n == n.uppercase() && n.length > 4 && !n.contains("ICICI")) n.lowercase().replaceFirstChar { it.uppercase() } else n
    return if (fixed.contains("bank", ignoreCase = true) || fixed.contains("card", ignoreCase = true)) fixed else "$fixed Bank"
}

/** The wallet's cards: every credit card with payments or a bill, with its limit, what's used and its open bill. */
internal fun walletCards(ctx: android.content.Context, s: AppState, open: List<Reminder>, today: String): List<WalletCard> {
    val hidden = Storage.hiddenAccounts(ctx)
    val types = Storage.accountRegistry(ctx).mapValues { it.value.second }
    val dueCards = open.filter { dueType(it) == DueType.CARD && it.account.isNotBlank() }.map { it.account }
    val month = today.take(7)
    return (s.rows.map { it.account } + dueCards).distinct().filter { a ->
        a !in hidden && ((isCardAcct(a) && types[a].let { it == null || it == "" || it == "card" }) || types[a] == "card") }
        .distinctBy { it.takeLast(4) }.map { a ->
            val due = open.firstOrNull { dueType(it) == DueType.CARD && it.account.takeLast(4) == a.takeLast(4) }
            val total = s.limits["$a#total"]?.first
            val avail = s.limits[a]?.let { it.first - Analytics.cardUsedSince(s.rows, a, it) }
            val bank = a.trim().split(" ").first()
            val mine = s.rows.filter { it.account == a }
            val spent = mine.filter { it.kind == Kind.EXPENSE && it.date.startsWith(month) }
            // The card's name on top and its bank under it, never the bank twice ("HDFC" over "HDFC BANK").
            WalletCard(a, "Credit card", bankLine(bank), true, a.filter { it.isDigit() }.takeLast(4), s.cardNetworks[a] ?: "",
                if (due != null) "Bill due" else "Nothing due", due?.amount ?: 0.0, total, if (total != null && avail != null) total - avail else null,
                due?.amount, due?.dueDate, spent.sumOf { it.amount }, spent.size, mine.newestFirst().take(5))
        }.sortedWith(compareBy<WalletCard> { it.dueDate == null }.thenBy { it.dueDate ?: "" }).let { WalletPrefs.finishes(ctx, it) }
}

/** The card wallet page (Bills, tap a card): the design's wallet, opened on the card that was tapped. */
@Composable internal fun CardWalletPage(s: AppState, account: String, onRowClick: (Row) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val today = Dates.today()
    val open = remember(s.reminders, s.rows, s.reminderState) {
        val all = scheduledDues(ctx, s.reminders, s.rows, today)
        val auto = autoSettledReminders(all, s.rows)
        all.filter { r -> !(s.reminderState[r.id] ?: (r.id in auto || r.done)) }.sortedBy { it.dueDate }
    }
    val cards = remember(open, s.rows, s.limits, s.cardNetworks) { walletCards(ctx, s, open, today) }
    if (cards.isEmpty()) { LaunchedEffect(Unit) { onBack() }; return }
    var settings by remember { mutableStateOf(cards.associate { it.account to WalletPrefs.get(ctx, it.account) }) }
    CardWalletScreen(cards, settings, onSettings = { a, w -> WalletPrefs.set(ctx, a, w); settings = settings + (a to w) },
        onRowClick = onRowClick, onBack = onBack, startAccount = cards.firstOrNull { it.account.takeLast(4) == account.takeLast(4) }?.account)
}

/** A card's switches in the wallet, kept on this phone. "Remind me before the due date" stops that card's bill alerts. */
internal object WalletPrefs {
    private fun sp(c: android.content.Context) = c.getSharedPreferences("zelu_cards", android.content.Context.MODE_PRIVATE)
    fun get(c: android.content.Context, a: String) = WalletSettings(remind = sp(c).getBoolean("remind|$a", true))
    fun set(c: android.content.Context, a: String, w: WalletSettings) { sp(c).edit().putBoolean("remind|$a", w.remind).apply() }
    /** Each card keeps the finish it was first shown in (the first one copper), on Bills and in the wallet, however they are sorted. */
    fun finishes(c: android.content.Context, cards: List<WalletCard>): List<WalletCard> {
        val p = sp(c); var next = p.all.keys.count { it.startsWith("finish|") }
        return cards.map { w ->
            val k = "finish|" + w.account
            w.copy(finish = if (p.contains(k)) p.getInt(k, 0) else (next++).also { p.edit().putInt(k, it).apply() })
        }
    }
    fun remind(c: android.content.Context, a: String): Boolean = a.isBlank() || sp(c).getBoolean("remind|$a", true)
}
