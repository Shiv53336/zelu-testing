@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.koolicream.zelu

// The Payments page's own pieces, from the design: the Filter sheet (type, category tiles with counts, an amount range,
// paid with, "Show 9 payments"), the Sort sheet that asks one payment at a time "What was this?", and the Search page.

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private val SortGold = Color(0xFFC8A04E)

/** The Payments filter. [max] null means no upper limit. Categories use "To sort" for payments with no category yet. */
data class PayFilter(val type: String = "All", val cats: Set<String> = emptySet(), val methods: Set<String> = emptySet(),
                              val min: Double = 0.0, val max: Double? = null, val day: String? = null) {
    val count: Int get() = (if (type != "All") 1 else 0) + cats.size + methods.size + (if (min > 0 || max != null) 1 else 0) + (if (day != null) 1 else 0)
    fun matches(r: Row, method: String): Boolean =
        (type == "All" || (type == "Spent" && r.direction == Dir.DEBIT) || (type == "Received" && r.direction == Dir.CREDIT)) &&
            (cats.isEmpty() || payCat(r) in cats) && (methods.isEmpty() || method in methods) &&
            r.amount >= min && (max == null || r.amount <= max) && (day == null || r.date == day)
}

/** The category a payment shows under, in the list and in the filter: "To sort" when nothing sorted it, "Received" for plain money in. */
internal fun payCat(r: Row): String = when {
    r.kind == Kind.EXPENSE && r.category == "Unknown" -> "To sort"
    r.kind == Kind.INCOME && r.category in setOf("Income", "Transfer", "Unknown") -> "Received"
    else -> catName(r.category)
}

/** A round number just above [v], for the top of the amount range. */
private fun niceTop(v: Double): Double {
    if (v <= 1000) return 1000.0
    val p = Math.pow(10.0, Math.floor(Math.log10(v)))
    return listOf(1.0, 2.0, 2.5, 5.0, 10.0).map { it * p }.first { it >= v }
}

/** The Filter sheet. [rows] are the period's payments; nothing changes until "Show N payments". */
@Composable internal fun PayFilterSheet(rows: List<Row>, method: (Row) -> String, start: PayFilter, onApply: (PayFilter) -> Unit, onDismiss: () -> Unit) {
    var t by remember { mutableStateOf(start) }
    // The top of the range: most payments fit under it; anything larger counts as "and over".
    val top = remember(rows) { niceTop(rows.map { it.amount }.sorted().let { if (it.isEmpty()) 0.0 else it[(it.size * 0.9).toInt().coerceAtMost(it.size - 1)] }) }
    val n = rows.count { t.matches(it, method(it)) }
    ZSheet(onDismiss, slimHandle = true) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Filter", color = ZColor.Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.44).sp, modifier = Modifier.weight(1f))
                Row(Modifier.heightIn(min = 44.dp).alpha(if (t.count > 0) 1f else 0.35f).clip(CircleShape).clickable(enabled = t.count > 0, role = Role.Button) { t = PayFilter() }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    DuoIcon(PayReset, 16.dp, ZColor.Ink)
                    Spacer(Modifier.width(6.dp))
                    Text("Reset", color = ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.width(8.dp))
                SheetClose(onDismiss)
            }
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                // Type
                Row(Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(24.dp)).background(PayKey).padding(4.dp)) {
                    listOf("All", "Spent", "Received").forEach { k ->
                        Box(Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(20.dp)).background(if (t.type != k) Color.Transparent else if (ZTheme.dark) Color(0xFF333333) else ZColor.Card)
                            .clickable(role = Role.RadioButton) { t = t.copy(type = k) }, contentAlignment = Alignment.Center) {
                            Text(k, color = if (t.type == k) ZColor.Ink else RevMuted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                // Category tiles, with how many payments each would show; "To sort" first.
                val base = rows.filter { t.copy(cats = emptySet()).matches(it, method(it)) }
                val counts = base.groupingBy { payCat(it) }.eachCount()
                val keys = (counts.keys + t.cats).distinct().sortedWith(compareBy({ it != "To sort" }, { -(counts[it] ?: 0) }))
                FilterHead("Category", t.cats.size)
                keys.chunked(4).forEach { line ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        line.forEach { k ->
                            val on = k in t.cats; val m = counts[k] ?: 0
                            val tint = catTint(k)
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(if (on) tint.copy(alpha = 0.12f) else Color.Transparent)
                                .then(if (on) Modifier.border(2.dp, tint, RoundedCornerShape(16.dp)) else Modifier)
                                .toggleable(on, role = Role.Checkbox) { t = t.copy(cats = if (on) t.cats - k else t.cats + k) }.padding(2.dp, 10.dp, 2.dp, 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Box {
                                    CatTile(k)
                                    if (on) Box(Modifier.align(Alignment.TopEnd).offset(6.dp, (-6).dp).size(24.dp).clip(CircleShape).background(ZColor.Card).padding(2.dp)
                                        .clip(CircleShape).background(ZColor.Ink), contentAlignment = Alignment.Center) {
                                        androidx.compose.material3.Icon(DIc.Check.line, null, Modifier.size(12.dp), tint = ZColor.Card)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                FitText(k, ZColor.Ink, 12.sp, fontWeight = FontWeight.SemiBold, minScale = 0.5f)
                                FitText(if (m == 1) "1 payment" else "$m payments", RevMuted, 11.sp, minScale = 0.5f)
                            }
                        }
                        repeat(4 - line.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                // Amount range
                val hi = t.max ?: top
                FilterHead("Amount", 0, when {
                    t.min <= 0 && t.max == null -> "Any amount"
                    t.max == null -> "Over " + money(t.min)
                    t.min <= 0 -> "Under " + money(hi)
                    else -> money(t.min) + " – " + money(hi)
                })
                RangeSlider(value = t.min.toFloat().coerceIn(0f, top.toFloat())..hi.toFloat().coerceIn(0f, top.toFloat()), valueRange = 0f..top.toFloat(), steps = 29,
                    onValueChange = { r -> t = t.copy(min = r.start.toDouble(), max = if (r.endInclusive >= top.toFloat()) null else r.endInclusive.toDouble()) },
                    startThumb = { RangeThumb() }, endThumb = { RangeThumb() },
                    track = { st ->
                        // The design's thin line, dark between the two ends.
                        Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(PayKey)) {
                            val a = (st.activeRangeStart / top.toFloat()).coerceIn(0f, 1f); val b = (st.activeRangeEnd / top.toFloat()).coerceIn(0f, 1f)
                            Row(Modifier.fillMaxSize()) {
                                if (a > 0f) Spacer(Modifier.weight(a))
                                if (b > a) Box(Modifier.weight(b - a).fillMaxHeight().background(ZColor.Ink))
                                if (b < 1f) Spacer(Modifier.weight(1f - b))
                            }
                        }
                    })
                // Paid with
                val methods = remember(rows) { rows.map(method).filter { it.isNotBlank() }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key } }
                if (methods.size > 1) {
                    FilterHead("Paid with", t.methods.size)
                    methods.chunked(3).forEach { line -> Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        line.forEach { k ->
                            val on = k in t.methods
                            val m = rows.count { t.copy(methods = setOf(k)).matches(it, method(it)) }
                            Column(Modifier.weight(1f).heightIn(min = 84.dp).clip(RoundedCornerShape(16.dp)).background(if (on) ZColor.Card else PayKey)
                                .then(if (on) Modifier.border(2.dp, ZColor.Ink, RoundedCornerShape(16.dp)) else Modifier)
                                .toggleable(on, role = Role.Checkbox) { t = t.copy(methods = if (on) t.methods - k else t.methods + k) }.padding(4.dp, 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)) {
                                DuoIcon(if (k == "UPI") PhMore.DeviceMobile else if (k == "Cash") PhMore.Money else if (k.endsWith(" card")) PhMore.CreditCard else PhMore.Bank, 24.dp, ZColor.Ink)
                                FitText(k, ZColor.Ink, 13.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, minScale = 0.6f)
                                Text("$m", color = RevMuted, fontSize = 11.sp)
                            }
                        }
                        repeat(3 - line.size) { Spacer(Modifier.weight(1f)) }
                    } }
                }
                Spacer(Modifier.height(16.dp))
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(PayKey))
            SheetPill(if (n == 0) "No payments match" else if (n == 1) "Show 1 payment" else "Show $n payments", n > 0, Modifier.fillMaxWidth().padding(20.dp, 12.dp, 20.dp, 20.dp)) { onApply(t) }
        }
    }
}

@Composable private fun FilterHead(t: String, on: Int, value: String? = null) =
    Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(t, color = RevMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        if (on > 0) Text("$on", color = ZColor.Paper, fontSize = 11.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(CircleShape).background(ZColor.Ink).padding(horizontal = 7.dp, vertical = 2.dp))
        if (value != null) FitText(value, ZColor.Ink, 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
    }

/** The colour and two-tone tile of a category in these sheets, the same as in the list. */
private fun catTint(k: String): Color = when (k) { "To sort" -> SortGold; "Received" -> payIcon(false, true, k).second; else -> catColor(k) }
@Composable private fun CatTile(k: String) = Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(payTile(catTint(k))), contentAlignment = Alignment.Center) {
    InkDuo(payIcon(k == "To sort", k == "Received", k).first, 22.dp, catTint(k))
}

@Composable private fun RangeThumb() = Box(Modifier.size(24.dp).shadow(2.dp, CircleShape).clip(CircleShape).background(ZColor.Card).border(2.dp, ZColor.Ink, CircleShape))

/** The round grey × at a sheet's top. */
@Composable private fun SheetClose(onClick: () -> Unit) = Box(Modifier.size(44.dp).clip(CircleShape).background(PayKey).clickable(role = Role.Button, onClick = onClick)
    .semantics { contentDescription = "Close" }, contentAlignment = Alignment.Center) { DuoIcon(DIc.X, 18.dp, ZColor.Ink) }

/** The sheet's main button: a 56 tall black pill, soft grey until it can be pressed. */
@Composable private fun SheetPill(text: String, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) =
    Box(modifier.heightIn(min = 56.dp).clip(RoundedCornerShape(28.dp)).background(if (enabled) ZColor.Ink else PayKey).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center) {
        FitText(text, if (enabled) ZColor.Card else RevMuted, 16.sp, fontWeight = FontWeight.SemiBold, minScale = 0.6f, modifier = Modifier.padding(horizontal = 12.dp))
    }

private val PayReset by lazy { PhIcon(phVec("PayResetT", "M216,128a88,88,0,1,1-88-88A88,88,0,0,1,216,128Z"), phVec("PayResetL", "M224,128a96,96,0,0,1-94.71,96H128A95.38,95.38,0,0,1,62.1,197.8a8,8,0,0,1,11-11.63A80,80,0,1,0,71.43,71.39a3.07,3.07,0,0,1-.26.25L44.59,96H72a8,8,0,0,1,0,16H24a8,8,0,0,1-8-8V56a8,8,0,0,1,16,0V85.8L60.25,60A96,96,0,0,1,224,128Z")) }

/**
 * Sort, one payment at a time: "1 of 3", "What was this?", the payment, category tiles, "Do the same for all N payments
 * to X", Skip and "Save as Food". A payment sorted along the way (by "do the same") is passed over.
 */
@Composable internal fun SortSheet(s: AppState, ids: List<String>, onClose: () -> Unit) {
    var i by remember { mutableIntStateOf(0) }
    var pick by remember { mutableStateOf<String?>(null) }
    var same by remember { mutableStateOf(true) }
    val byId = s.rows.associateBy { it.id }
    // Skip past ones already sorted.
    var cur = i
    while (cur < ids.size && byId[ids[cur]]?.let { it.kind == Kind.EXPENSE && it.category == "Unknown" } != true) cur++
    if (cur >= ids.size) { LaunchedEffect(Unit) { onClose() }; return }
    val x = byId.getValue(ids[cur])
    val payee = x.counterparty?.takeIf { it.isNotBlank() }
    val sameCount = if (payee == null) 1 else s.rows.count { it.counterparty == payee && it.kind == Kind.EXPENSE && it.category == "Unknown" }
    // The same name as in the list, not the bank's capitals.
    val shown = rowTitle(x)
    fun next() { pick = null; same = true; i = cur + 1 }
    ZSheet(onClose, slimHandle = true) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (ids.size > 1) "${cur + 1} of ${ids.size}" else "Sort", color = RevMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                SheetClose(onClose)
            }
            Text("What was this?", color = ZColor.Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.44).sp, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 16.dp).clip(RoundedCornerShape(16.dp)).background(PayKey).padding(12.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) {
                PhTile(pick?.let { PhMore.forCategory(it) } ?: PhMore.Question, pick?.let { catColor(it) } ?: SortGold, PhMove.POP, play = pick, tileSize = 44.dp, iconSize = 22.dp, corner = 12.dp,
                    tileColor = payTile(pick?.let { catColor(it) } ?: SortGold))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(shown, color = ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(listOf(prettyDate(x.date), TxnTime.label(x), methodOf(x)).filter { it.isNotBlank() }.joinToString(" · "), color = RevMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FitText(money(x.amount), ZColor.Ink, 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.widthIn(max = 110.dp))
            }
            val cats = remember { (Classifier.CATEGORIES.keys + CustomCats.names).filter { it != "Investment" && it != "EMI" }.distinct() }
            Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState())) {
                cats.chunked(4).forEach { line ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        line.forEach { c ->
                            val on = c == pick
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(if (on) PayKey else Color.Transparent)
                                .then(if (on) Modifier.border(2.dp, ZColor.Ink, RoundedCornerShape(16.dp)) else Modifier)
                                .selectable(on, role = Role.RadioButton) { pick = c }.padding(2.dp, 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                CatTile(c)
                                Spacer(Modifier.height(6.dp))
                                FitText(c, ZColor.Ink, 12.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, minScale = 0.5f)
                            }
                        }
                        repeat(4 - line.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            if (payee != null) Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Checkbox) { same = !same },
                verticalAlignment = Alignment.CenterVertically) {
                Checkbox(same, { same = it }, colors = CheckboxDefaults.colors(checkedColor = ZColor.Ink, checkmarkColor = ZColor.Paper))
                Text(if (sameCount > 1) "Do the same for all $sameCount payments to $shown" else "Next time, sort $shown by itself",
                    color = ZColor.Ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.heightIn(min = 56.dp).clip(RoundedCornerShape(28.dp)).background(PayKey).clickable(role = Role.Button) { next() }.padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center) { Text("Skip", color = ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                SheetPill(pick?.let { "Save as $it" } ?: "Pick a category", pick != null, Modifier.weight(1f)) {
                    val c = pick ?: return@SheetPill
                    s.decide(x.id, Kind.EXPENSE, c, payee, same && payee != null)
                    next()
                }
            }
        }
    }
}

/**
 * Does this payment match what was typed? Names, categories, notes, the account or card ("HDFC", "4821") and amounts typed
 * the way the app shows them: 2499, 2,499, ₹2,499 or 60.50.
 */
internal fun payMatches(r: Row, f: String, method: String): Boolean {
    val words = listOf(r.counterparty ?: "", rowTitle(r), catName(r.category), payCat(r), Notes.of(r) ?: "", r.account, AccountBook.displayName(r.account), method,
        if (r.source == "manual") r.raw else "")
    if (words.any { it.lowercase().contains(f) }) return true
    val num = f.replace(",", "").replace("₹", "").replace("rs.", "").replace("rs", "").trim()
    if (num.isEmpty() || !num.all { it.isDigit() || it == '.' } || num.count { it == '.' } > 1) return false
    val whole = r.amount.toLong().toString()
    val exact = String.format(java.util.Locale.US, "%.2f", r.amount)
    return if ('.' in num) exact.startsWith(num) || exact.removeSuffix("0").startsWith(num) else whole.startsWith(num)
}

/** Search: its own page, keyboard open, results as you type. Names, amounts like 375, categories or notes. */
@Composable internal fun PaySearchPage(s: AppState, rows: List<Row>, method: (Row) -> String, onClose: () -> Unit) {
    var q by remember { mutableStateOf(s.query) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val f = q.trim().lowercase()
    val hits = remember(rows, f, Notes.byId) { if (f.isEmpty()) emptyList() else rows.filter { payMatches(it, f, method(it)) }.newestFirst().take(200) }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        PageWindow()
        Column(Modifier.fillMaxSize().background(ZColor.Paper).statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(PhMore.CaretLeft, "Back", true, onClick = onClose)
                Text("Search", color = ZColor.Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 52.dp).clip(RoundedCornerShape(16.dp)).background(ZColor.Card).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically) {
                DuoIcon(PaySearchIcon, 18.dp, ZColor.Ink)
                Spacer(Modifier.width(10.dp))
                BasicTextField(q, { q = it.take(40) }, singleLine = true, textStyle = TextStyle(fontFamily = androidx.compose.material3.LocalTextStyle.current.fontFamily, color = ZColor.Ink, fontSize = 16.sp), cursorBrush = SolidColor(ZColor.Ink),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), modifier = Modifier.weight(1f).focusRequester(focus),
                    decorationBox = { inner -> if (q.isEmpty()) Text("Swiggy, 2,499, groceries, a note", color = RevMuted, fontSize = 16.sp); inner() })
                if (q.isNotEmpty()) RvCircle(DIc.X, "Clear search") { q = "" }
            }
            Text(if (f.isEmpty()) "Names, amounts like 2,499, notes or a card" else if (hits.isEmpty()) "Nothing found for \u201C${q.trim()}\u201D" else
                (if (hits.size == 1) "1 payment" else "${hits.size} payments"), color = RevMuted, fontSize = 13.sp, modifier = Modifier.padding(4.dp, 10.dp))
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(hits.groupBy { it.date }.toList(), key = { it.first }) { (day, list) ->
                    Column {
                        Text(prettyDate(day), color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(4.dp, 12.dp, 4.dp, 8.dp))
                        RecentCard(list.map { r -> payToRecent(r, method(r)) }, { p -> s.detailRow = list.firstOrNull { it.id.hashCode().toLong() == p.id } }, quiet = false, compact = true)
                    }
                }
            }
        }
    }
}

/** One payment as a row of the time-rail card. The name is written as on the payment's own page ("Krishna Stores", or
 *  "Card payment" when the message names no one), with how it was paid beside the category: "Food · HDFC card". */
internal fun payToRecent(r: Row, method: String): RecentPay {
    val sec = TxnTime.secondsOf(r)
    val unsorted = r.kind == Kind.EXPENSE && r.category == "Unknown"
    val named = r.counterparty?.takeIf { it.isNotBlank() }
    return RecentPay(r.id.hashCode().toLong(), if (unsorted || named != null) rowTitle(r) else payCat(r), payCat(r), r.amount,
        TxnTime.label(r), if (sec < 0) -1 else sec / 60,
        unsorted = unsorted, received = r.direction == Dir.CREDIT, method = method,
        off = r.id in Analytics.notCounted, brand = named ?: "", picked = Picking.has(r))
}

internal val PaySearchIcon by lazy { PhIcon(phVec("SrT2", "M192,112a80,80,0,1,1-80-80A80,80,0,0,1,192,112Z"),
    phVec("SrL2", "M229.66,218.34l-50.07-50.06a88.11,88.11,0,1,0-11.31,11.31l50.06,50.07a8,8,0,0,0,11.32-11.32ZM40,112a72,72,0,1,1,72,72A72.08,72.08,0,0,1,40,112Z")) }
