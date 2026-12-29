package com.koolicream.zelu

import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.MoveToInbox
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.runtime.Composable
import androidx.compose.ui.composed
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

@Composable internal fun AcctLogo(key: String, size: Int = 38) {
    val logo = bankLogoRes(key)
    Box(Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.29f).dp)).background(Color.White), contentAlignment = Alignment.Center) {
        if (logo != null) androidx.compose.foundation.Image(painter = androidx.compose.ui.res.painterResource(logo),
            contentDescription = null, modifier = Modifier.size((size * 0.68f).dp))
        else BankMark(key)
        NetBadge(key, (size * 0.42f).dp, Modifier.align(Alignment.BottomEnd))
    }
}

@Composable internal fun SheetButton(text: String, main: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.clip(zRound(14.dp)).background(if (main) ZColor.Accent else ZColor.Card).clickable { onClick() }.padding(vertical = 13.dp),
        contentAlignment = Alignment.Center) {
        Text(text, color = if (main) ZColor.AccentInk else ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable internal fun Cta(text: String, onClick: () -> Unit) {
    Box(
        Modifier.zFill(zRound(26.dp), ZColor.Accent)
            .clickable { onClick() }.padding(horizontal = 30.dp, vertical = 13.dp),
    ) { Text(text, color = ZColor.AccentInk, fontWeight = FontWeight.SemiBold, fontSize = 15.sp) }
}

@Composable internal fun OnbPoint(title: String, sub: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).zFill(zRound(5.dp), ZColor.Accent))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, color = ZColor.Muted, fontSize = 12.sp)
        }
    }
}

// The greeting for the home top bar: a random line for the time of day, chosen when the screen opens.
@Composable internal fun greetingPick(): String {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    val pool = when {
        hour < 12 -> stringArrayResource(R.array.greet_morning) + stringArrayResource(R.array.greet_any)
        hour < 17 -> stringArrayResource(R.array.greet_afternoon) + stringArrayResource(R.array.greet_any)
        else -> stringArrayResource(R.array.greet_evening) + stringArrayResource(R.array.greet_any)
    }
    return remember { pool.random() }
}

@Composable internal fun BrandBar(name: String = "") {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // The logo matches the 44dp buttons on the right, so the whole row lines up on one centre.
        Box { LogoMark(44f, round = true); SantaCap(Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-10).dp)) }
        Spacer(Modifier.width(12.dp))
        if (name.isNotBlank()) {
            // The greeting word stays small on top; the name is large below it and trims with "…" so it never runs under the icons.
            val template = greetingPick()
            // Keep the punctuation of the line: "Hey!" and "Namaste!" show their exclamation mark.
            val word = template.replace(", %1\$s", "").replace(" %1\$s", "").replace("%1\$s", "").trim()
            Column(Modifier.weight(1f, fill = false)) {
                Text(word, color = ZColor.Muted, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text(name, color = ZColor.Ink, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 24.sp, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        } else Row {
            Text(stringResource(R.string.ze), color = ZColor.Ink, fontWeight = FontWeight.SemiBold, fontSize = 23.sp)
            Text(stringResource(R.string.lu), color = ZColor.Accent, fontWeight = FontWeight.SemiBold, fontSize = 23.sp)
        }
    }
}

// Wraps an account or card tile. "Mark as closed" sits behind a small ⋯ in the corner instead of a line of text under
// every tile. A closed one is frozen: a cool blue wash, and its ❄ tag reopens it.
@Composable internal fun ClosableFrame(
    closed: Boolean, radius: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier, onToggle: () -> Unit,
    onChangeType: (() -> Unit)? = null, onRemove: (() -> Unit)? = null, onHide: (() -> Unit)? = null, content: @Composable () -> Unit,
) {
    val ice = Color(0xFF6FA8D6)
    var menu by remember { mutableStateOf(false) }
    Box(modifier) {
        content()
        if (closed) {
            Box(Modifier.matchParentSize().clip(RoundedCornerShape(radius)).background(ice.copy(alpha = 0.34f)))
            Text(stringResource(R.string.closed_reopen), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).clip(zRound(8.dp)).background(ice)
                    .clickable { onToggle() }.padding(horizontal = 8.dp, vertical = 3.dp))
        } else Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.18f)).clickable { menu = true }
                .buttonLabel("More"), contentAlignment = Alignment.Center) {
                ZGlyph("⋯", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Unspoken)
            }
            ZMenu(expanded = menu, onDismissRequest = { menu = false }) {
                // Savings, card, loan, deposit or wallet: opens the account's own choices.
                if (onChangeType != null) androidx.compose.material3.DropdownMenuItem(text = { Text(stringResource(R.string.change_type)) }, onClick = { menu = false; onChangeType() })
                androidx.compose.material3.DropdownMenuItem(text = { Text(stringResource(R.string.mark_as_closed)) }, onClick = { menu = false; onToggle() })
                // Not your account at all: shows the messages it came from, with Remove to take it away.
                // Hide: off Home only, payments still count. Remove: the account and its payments go.
                if (onHide != null) androidx.compose.material3.DropdownMenuItem(text = { Text(stringResource(R.string.hide_account)) }, onClick = { menu = false; onHide() })
                if (onRemove != null) androidx.compose.material3.DropdownMenuItem(text = { Text(stringResource(R.string.remove_account), color = ZColor.Warn) }, onClick = { menu = false; onRemove() })
            }
        }
    }
}

// A small ⓘ: tap it to read what a number means. Explanations live here instead of under every card.
@Composable internal fun InfoDot(text: String, title: String = "", tint: Color = ZColor.Muted) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.minimumInteractiveComponentSize().size(28.dp).clip(CircleShape).clickable { open = true }.buttonLabel("What this means"), contentAlignment = Alignment.Center) {
        ZGlyph("ⓘ", color = tint, fontSize = 15.sp, modifier = Unspoken)
    }
    if (open) androidx.compose.ui.window.Dialog(onDismissRequest = { open = false }) {
        Column(Modifier.fillMaxWidth().zCard(zRound(20.dp)).padding(20.dp)) {
            if (title.isNotEmpty()) { Text(title, color = ZColor.Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(8.dp)) }
            Text(text, color = ZColor.InkSoft, fontSize = 14.sp, lineHeight = 20.sp)
            Spacer(Modifier.height(14.dp))
            Text(stringResource(R.string.ok), color = ZColor.Accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.End).clip(zRound(8.dp)).clickable { open = false }.padding(horizontal = 10.dp, vertical = 6.dp))
        }
    }
}

// A hint shown once, the first time, with "Got it"; never again after that.
@Composable internal fun OnceHint(key: String, text: String) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val sp = remember { ctx.getSharedPreferences("zelu_hints", android.content.Context.MODE_PRIVATE) }
    var seen by remember { mutableStateOf(sp.getBoolean(key, false)) }
    if (seen) return
    Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(zRound(12.dp)).background(ZColor.OrangeSoft).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = ZColor.InkSoft, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(stringResource(R.string.got_it), color = ZColor.Accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 8.dp).clip(zRound(8.dp)).clickable { sp.edit().putBoolean(key, true).apply(); seen = true }
                .padding(horizontal = 6.dp, vertical = 4.dp))
    }
}

// For TalkBack: a tap target that shows only a symbol or an icon is read by this label, as a button.
internal fun Modifier.buttonLabel(label: String): Modifier =
    semantics { contentDescription = label; role = androidx.compose.ui.semantics.Role.Button }

// What TalkBack says for something that shows its meaning only by a symbol or a colour.
internal fun Modifier.spoken(label: String): Modifier = semantics { contentDescription = label }

// A symbol drawn for the eye ("‹", "✓") that TalkBack would otherwise read out.
internal val Unspoken: Modifier = Modifier.clearAndSetSemantics {}

// A row that ticks on and off, read by TalkBack as a checkbox with its state.
internal fun Modifier.checkRow(on: Boolean, flip: () -> Unit): Modifier =
    toggleable(value = on, role = androidx.compose.ui.semantics.Role.Checkbox) { flip() }

// One option in a list where one is picked, read as selected or not.
internal fun Modifier.choice(selected: Boolean, pick: () -> Unit): Modifier =
    selectable(selected = selected, role = androidx.compose.ui.semantics.Role.RadioButton) { pick() }

// label names the button for TalkBack; dotLabel says what the dot means when it shows.
@Composable internal fun TopIcon(label: String, onClick: () -> Unit, dot: Boolean = false, dotLabel: String = "", content: @Composable () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(zIconShape()).background(ZColor.Tile)
            .border(1.dp, ZColor.Line, CircleShape).clickable { onClick() }
            .buttonLabel(if (dot && dotLabel.isNotEmpty()) "$label, $dotLabel" else label),
        contentAlignment = Alignment.Center,
    ) {
        content()
        if (dot) Box(Modifier.align(Alignment.TopEnd).padding(9.dp).size(8.dp).zFill(zRound(4.dp), ZColor.Accent))
    }
}

@Composable internal fun FunnelIcon() {
    val c = Color(if (ZTheme.dark) 0xFFA78BFA else 0xFF8B5CF6)
    Canvas(Modifier.size(18.dp)) {
        val w = size.width; val h = size.height
        val path = Path().apply {
            moveTo(w * 0.05f, h * 0.1f); lineTo(w * 0.95f, h * 0.1f); lineTo(w * 0.6f, h * 0.5f)
            lineTo(w * 0.6f, h * 0.9f); lineTo(w * 0.4f, h * 0.78f); lineTo(w * 0.4f, h * 0.5f); close()
        }
        drawPath(path, c, style = Stroke(width = 2.2f, cap = StrokeCap.Round))
    }
}

// The calculator icon, drawn like the home mock: a rounded body, a display line and a 3 by 2 grid of keys, in the theme
// ink with a 2dp line, the same weight as the menu icon.
@Composable internal fun CalcIcon() {
    androidx.compose.foundation.Canvas(Modifier.size(20.dp)) {
        val k = size.width / 24f
        val ink = ZColor.Ink
        val round = androidx.compose.ui.graphics.StrokeCap.Round
        val line = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f * k, cap = round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        fun o(x: Float, y: Float) = androidx.compose.ui.geometry.Offset(x * k, y * k)
        drawRoundRect(color = ink, topLeft = o(5f, 3f), size = androidx.compose.ui.geometry.Size(14f * k, 18f * k),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * k), style = line)
        drawLine(color = ink, start = o(8f, 7f), end = o(16f, 7f), strokeWidth = 2f * k, cap = round)
        listOf(8.5f to 12f, 12f to 12f, 15.5f to 12f, 8.5f to 16f, 12f to 16f, 15.5f to 16f).forEach { (x, y) ->
            drawCircle(color = ink, radius = 0.9f * k, center = o(x, y))
        }
    }
}

@Composable internal fun MenuIcon() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(3) { Box(Modifier.width(16.dp).height(2.dp).clip(zRound(1.dp)).background(ZColor.Ink)) }
    }
}

@Composable internal fun MenuRow(
    title: String, sub: String, icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color = ZColor.Accent, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 18.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).clip(zRound(11.dp)).background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, color = ZColor.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (trailing != null) { Spacer(Modifier.width(8.dp)); trailing() }
        androidx.compose.material3.Icon(Icons.Rounded.ChevronRight, null, tint = ZColor.Muted, modifier = Modifier.size(20.dp))
    }
}

@Composable internal fun PickChip(label: String, selected: Boolean, lead: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    // The one chip look (see ZChip), with room for a small picture before the label.
    Box(Modifier.heightIn(min = 48.dp).clip(zRound(20.dp)).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Row(Modifier.clip(zRound(20.dp)).background(if (selected) ZColor.Accent else ZColor.Paper)
            .border(1.dp, if (selected) ZColor.Accent else ZColor.Line, zRound(20.dp))
            .padding(start = if (lead != null) 8.dp else 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (lead != null) { lead(); Spacer(Modifier.width(8.dp)) }
            Text(label, color = if (selected) ZColor.AccentInk else ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable internal fun MenuSection(label: String) {
    Text(label, color = ZColor.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 2.dp))
}

@Composable internal fun BottomNav(view: Tab, modifier: Modifier, onPick: (Tab) -> Unit) {
    // Floating glass bar from the approved mock. A glass capsule slides (and stretches mid-way) to the open tab; drag along the bar to scrub.
    // Custom icons drawn for Zelu: each has one coloured part that moves when its tab opens (door rises, receipt lines draw, slice spins, dot pops).
    data class NavItem(val key: Tab, val label: String, val light: Long, val dark: Long)
    val items = listOf(
        NavItem(Tab.LEDGER, "Home", 0xFFC8A04E, 0xFFD4B06A), NavItem(Tab.PAYEES, "Payments", 0xFFC8A04E, 0xFFD4B06A),
        NavItem(Tab.SPEND, "Insights", 0xFFC8A04E, 0xFFD4B06A), NavItem(Tab.DUES, "Bills", 0xFFC8A04E, 0xFFD4B06A),
    )
    val sel = items.indexOfFirst { it.key == view }.coerceAtLeast(0)
    val pos = remember { androidx.compose.animation.core.Animatable(sel.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    val cubic = androidx.compose.animation.core.CubicBezierEasing(0.33f, 1f, 0.68f, 1f)   // 1-(1-k)^3
    var from by remember { mutableStateOf(sel.toFloat()) }
    var to by remember { mutableStateOf(sel.toFloat()) }
    LaunchedEffect(sel) { if (!dragging) { from = pos.value; to = sel.toFloat(); pos.animateTo(to, tween(380, easing = cubic)) } }
    val scope = rememberCoroutineScope()
    val dark = ZTheme.dark
    val shape = RoundedCornerShape(36.dp)
    // Glass: no backdrop blur on most phones, so the fill is a little more solid than the mock's 62%.
    val glass = if (dark) Color(0xFF28282C).copy(alpha = 0.90f) else Color(0xFFFAFAFC).copy(alpha = 0.90f)
    val hi = if (dark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.9f)
    val edge = if (dark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
    val rim = androidx.compose.ui.graphics.Brush.verticalGradient(0f to hi, 0.12f to edge, 1f to edge)
    Box(
        modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(start = 14.dp, end = 14.dp, bottom = 16.dp)
            .fillMaxWidth().height(72.dp)
            .shadow(18.dp, shape, ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.14f))
            .clip(shape).background(glass).border(1.dp, rim, shape)
            .padding(6.dp)
            .pointerInput(items.size) {
                val w = size.width / items.size.toFloat()
                detectHorizontalDragGestures(
                    onDragStart = { o -> dragging = true; scope.launch { pos.snapTo(((o.x - w / 2) / w).coerceIn(0f, items.size - 1f)) } },
                    onDragEnd = { dragging = false; val i = kotlin.math.round(pos.value).toInt(); from = pos.value; to = i.toFloat(); scope.launch { pos.animateTo(i.toFloat(), tween(380, easing = cubic)) }; onPick(items[i].key) },
                    onDragCancel = { dragging = false; from = pos.value; to = sel.toFloat(); scope.launch { pos.animateTo(sel.toFloat(), tween(380, easing = cubic)) } },
                ) { ch, dx -> ch.consume(); scope.launch { pos.snapTo((pos.value + dx / w).coerceIn(0f, items.size - 1f)) }
                    val i = kotlin.math.round(pos.value).toInt(); if (items[i].key != view) onPick(items[i].key) }
            },
    ) {
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
            val w = maxWidth / items.size
            // One bulge per move, sized by distance (capped at 34dp); a fixed 10dp while the finger drags.
            val span = to - from
            val t = if (span == 0f) 1f else ((pos.value - from) / span).coerceIn(0f, 1f)
            val stretch = if (dragging) 10.dp else (kotlin.math.sin(t * Math.PI).toFloat() * minOf(34f, kotlin.math.abs(span) * w.value * 0.25f)).dp
            val cs = RoundedCornerShape(30.dp)
            Box(Modifier.offset(x = w * pos.value - stretch / 2).width(w + stretch).fillMaxHeight()
                .shadow(8.dp, cs, ambientColor = Color.Black.copy(alpha = 0.08f), spotColor = Color.Black.copy(alpha = 0.10f))
                .clip(cs).background(if (dark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.9f))
                .border(1.dp, androidx.compose.ui.graphics.Brush.verticalGradient(0f to hi, 0.15f to Color.Transparent), cs))
        }
        Row(Modifier.fillMaxSize()) {
            items.forEachIndexed { i, t ->
                val on = i == sel
                val src = remember { MutableInteractionSource() }
                val dip by androidx.compose.animation.core.animateFloatAsState(if (on) 1.08f else 1f, tween(250, easing = ZEaseOut), label = "dip")
                val tc by androidx.compose.animation.animateColorAsState(if (on) ZColor.Ink else ZColor.Muted, tween(200), label = "tc")
                Column(
                    Modifier.weight(1f).fillMaxHeight().clickable(interactionSource = src, indication = null) { onPick(t.key) }
                        .testTag("nav-" + t.key.key).buttonLabel(t.label),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    NavGlyph(i, on, if (on) Color(if (dark) 0xFFD4B06A else 0xFFC8A04E) else Color(0xFF8A8A8A), tc,
                        Modifier.size(28.dp).graphicsLayer { scaleX = dip; scaleY = dip })
                    Spacer(Modifier.height(3.dp))
                    Text(t.label, color = tc, fontSize = 11.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, modifier = Unspoken)
                }
            }
        }
    }
}

private val navHouse by lazy { androidx.compose.ui.graphics.vector.PathParser().parsePathString("M12 2.8 2.6 10.4a1 1 0 0 0 .6 1.8H4.5V20a1.5 1.5 0 0 0 1.5 1.5h12a1.5 1.5 0 0 0 1.5-1.5v-7.8h1.3a1 1 0 0 0 .6-1.8z").toPath() }
private val navReceipt by lazy { androidx.compose.ui.graphics.vector.PathParser().parsePathString("M5.5 2h13A1.5 1.5 0 0 1 20 3.5V22l-2.7-1.8L14.7 22 12 20.2 9.3 22l-2.6-1.8L4 22V3.5A1.5 1.5 0 0 1 5.5 2z").toPath() }
private val navCalTop by lazy { androidx.compose.ui.graphics.vector.PathParser().parsePathString("M7 2a1 1 0 0 1 1 1v1h8V3a1 1 0 1 1 2 0v1h1a2.5 2.5 0 0 1 2.5 2.5V8H2.5V6.5A2.5 2.5 0 0 1 5 4h1V3a1 1 0 0 1 1-1z").toPath() }
private val navCalBody by lazy { androidx.compose.ui.graphics.vector.PathParser().parsePathString("M2.5 10h19v9a2.5 2.5 0 0 1-2.5 2.5H5A2.5 2.5 0 0 1 2.5 19z").toPath() }

// One tab icon on a 24-unit grid. Closed tabs sit at 55% ink; the open tab's coloured part plays its move once.
@Composable private fun NavGlyph(i: Int, on: Boolean, accent: Color, ink: Color, modifier: Modifier) {
    val still = com.koolicream.zelu.rememberReduceMotion()
    val k = remember { androidx.compose.animation.core.Animatable(1f) }
    val k2 = remember { androidx.compose.animation.core.Animatable(1f) }   // receipt's second line, 80ms behind
    LaunchedEffect(on) {
        if (on && !still) {
            k.snapTo(0f); k2.snapTo(0f)
            launch { k2.animateTo(1f, tween(450, delayMillis = 80, easing = ZEaseOut)) }
            k.animateTo(1f, tween(if (i == 2) 700 else if (i == 3) 400 else 450, easing = ZEaseOut))
        } else { k.snapTo(1f); k2.snapTo(1f) }
    }
    val a = if (on) 1f else 0.55f
    val paper = ZColor.Paper
    Canvas(modifier) {
        val u = size.minDimension / 24f
        scale(u, androidx.compose.ui.geometry.Offset.Zero) {
            val p = k.value
            when (i) {
                0 -> {
                    drawPath(navHouse, ink.copy(alpha = ink.alpha * a))
                    val h = 7f * p
                    drawRoundRect(accent, androidx.compose.ui.geometry.Offset(10f, 21.5f - h), androidx.compose.ui.geometry.Size(4f, h), androidx.compose.ui.geometry.CornerRadius(1f))
                }
                1 -> {
                    drawPath(navReceipt, ink.copy(alpha = ink.alpha * a))
                    val p2 = k2.value
                    drawLine(paper, androidx.compose.ui.geometry.Offset(8f, 8f), androidx.compose.ui.geometry.Offset(8f + 8f * p, 8f), 2f, StrokeCap.Round)
                    drawLine(accent, androidx.compose.ui.geometry.Offset(8f, 12.5f), androidx.compose.ui.geometry.Offset(8f + 5f * p2, 12.5f), 2f, StrokeCap.Round)
                }
                2 -> {
                    val r = 7.6f; val tl = androidx.compose.ui.geometry.Offset(12f - r, 12f - r); val sz = androidx.compose.ui.geometry.Size(2 * r, 2 * r)
                    drawCircle(ink.copy(alpha = ink.alpha * a), r, androidx.compose.ui.geometry.Offset(12f, 12f), style = Stroke(4.6f))
                    drawArc(accent.copy(alpha = a), -200f * (1f - p), 105.6f, false, tl, sz, style = Stroke(4.6f, cap = StrokeCap.Round))
                }
                else -> {
                    drawPath(navCalTop, ink.copy(alpha = ink.alpha * a)); drawPath(navCalBody, ink.copy(alpha = ink.alpha * a))
                    drawCircle(accent, 2.6f * p, androidx.compose.ui.geometry.Offset(15.5f, 15f))
                }
            }
        }
    }
}

@Composable internal fun NavButton(symbol: String, label: String = if (symbol == "‹") "Previous" else "Next", onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(zIconShape()).background(ZColor.Tile)
            .border(1.dp, ZColor.Line, CircleShape).clickable { onClick() }.buttonLabel(label),
        contentAlignment = Alignment.Center,
    ) { Text(symbol, color = ZColor.Ink, fontSize = 20.sp, modifier = Unspoken) }
}

@Composable internal fun DateChip(value: String, onClick: () -> Unit) {
    Box(
        Modifier.zCard(zRound(10.dp))
            .border(1.dp, ZColor.Line, zRound(10.dp)).clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) { Text(prettyDate(value), color = ZColor.Ink, fontSize = 13.sp) }
}

@Composable internal fun DropdownField(
    label: String, valueLabel: String, options: List<Pair<String, String>>,
    catIcons: Boolean = false, valueKey: String = "", leadIcon: ((String) -> Pair<androidx.compose.ui.graphics.vector.ImageVector, Color>)? = null,
    onPick: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = ZColor.InkSoft, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(92.dp))
        Box(Modifier.weight(1f)) {
            Row(
                Modifier.fillMaxWidth().zCard(zRound(20.dp))
                    .border(1.dp, ZColor.Line, zRound(20.dp))
                    .clickable { expanded = true }.padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (catIcons) { CatDot(valueKey, 26.dp); Spacer(Modifier.width(10.dp)) }
                else if (leadIcon != null) { leadIcon(valueKey).let { (ic, tn) -> IconDot(ic, tn, 26.dp) }; Spacer(Modifier.width(10.dp)) }
                Text(valueLabel, color = ZColor.Ink, fontSize = 14.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                ZGlyph("▾", color = ZColor.Muted, fontSize = 12.sp)
            }
            ZMenu(expanded = expanded, onDismissRequest = { expanded = false },
                modifier = Modifier.background(ZColor.Card).heightIn(max = 420.dp)) {
                options.forEach { (v, l) ->
                    DropdownMenuItem(
                        text = { Text(l, color = ZColor.Ink, fontWeight = if (v == valueKey) FontWeight.SemiBold else FontWeight.Normal) },
                        leadingIcon = if (catIcons) ({ CatDot(v, 28.dp) }) else if (leadIcon != null) ({ leadIcon(v).let { (ic, tn) -> IconDot(ic, tn, 28.dp) } }) else null,
                        onClick = { onPick(v); expanded = false })
                }
            }
        }
    }
}

@Composable internal fun IconDot(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, size: androidx.compose.ui.unit.Dp) {
    Box(Modifier.size(size).clip(zRound(8.dp)).background(tint.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
        androidx.compose.material3.Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.58f))
    }
}

// Small round tile with the category's icon in its colour ("All" gets a generic grid icon).
@Composable internal fun CatDot(cat: String, size: androidx.compose.ui.unit.Dp) {
    val all = cat == "All" || cat.isBlank()
    val tint = if (all) ZColor.Ink else catColor(cat)
    val icon = if (all) Icons.Rounded.Category else CatIcons.forCategory(cat)
    Box(Modifier.size(size).clip(zIconShape()).background(ZColor.Tile),
        contentAlignment = Alignment.Center) {
        if (icon != null) androidx.compose.material3.Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.6f))
        else Text(cat.take(1).uppercase(), color = tint, fontWeight = FontWeight.SemiBold, fontSize = (size.value * 0.42f).sp)
    }
}

// Chips wrap onto as many lines as they need; a sideways scroll hides most of a long list (categories).
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun ChipScroll(content: @Composable () -> Unit) {
    // Apple: the chips sit together on one grey track, like an iOS segmented control.
    if (ZStyle.apple) { FlowRow(Modifier.clip(zRound(10.dp)).background(ZColor.Muted.copy(alpha = 0.14f)).padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) { content() }; return }
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Suppress("UNUSED_PARAMETER")
@Composable internal fun Chip(label: String, selected: Boolean, filled: Boolean = false, onClick: () -> Unit) {
    // Every theme uses the one chip; [filled] is kept for callers and no longer changes the look.
    ZChip(label, selected) { onClick() }
}

// soft: a fainter outline, for the big Home cards (Recent, Accounts) that hold cards of their own.
@Composable internal fun Panel(soft: Boolean = false, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 14.dp).zCard(zRound(20.dp)).border(1.dp, if (soft) ZColor.Line.copy(alpha = 0.45f) else ZColor.Line, zRound(18.dp)).padding(18.dp),
        content = content,
    )
}

// A Panel drawn in slices for a long list inside a LazyColumn: its rounded top and bottom ends (with the same 14dp gap
// above and 18dp padding inside), and the rows between them on the same card colour and outline.
@Composable internal fun PanelEnd(top: Boolean) {
    if (top) Spacer(Modifier.height(14.dp))
    Box(Modifier.fillMaxWidth().height(18.dp).clipToBounds().drawBehind {
            val r = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx())
            val stroke = 1.dp.toPx()
            val y = if (top) 0f else -size.height
            drawRoundRect(ZColor.Card, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Size(size.width, size.height * 2), r)
            drawRoundRect(ZColor.Line, androidx.compose.ui.geometry.Offset(stroke / 2, y + stroke / 2),
                androidx.compose.ui.geometry.Size(size.width - stroke, size.height * 2 - stroke), r,
                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
        })
}

@Composable internal fun PanelSlice(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().drawBehind {
        drawRect(ZColor.Card)
        val s = 1.dp.toPx()
        drawLine(ZColor.Line, androidx.compose.ui.geometry.Offset(s / 2, 0f), androidx.compose.ui.geometry.Offset(s / 2, size.height), s)
        drawLine(ZColor.Line, androidx.compose.ui.geometry.Offset(size.width - s / 2, 0f), androidx.compose.ui.geometry.Offset(size.width - s / 2, size.height), s)
    }.padding(horizontal = 18.dp)) { content() }
}

// A heading that folds what is under it: its name, how many, and an arrow; tap anywhere on it to open or close.
/** The open/close arrow for a folding section: a clear chevron in a small round chip, big enough to see and tap. */
@Composable internal fun FoldArrow(open: Boolean, modifier: Modifier = Modifier) {
    Box(modifier.padding(start = 6.dp).size(26.dp).clip(zIconShape()).background(ZColor.Tile), contentAlignment = Alignment.Center) {
        androidx.compose.material3.Icon(
            if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = null, tint = ZColor.Ink, modifier = Modifier.size(20.dp))
    }
}

@Composable internal fun FoldHeading(title: String, count: Int, open: Boolean, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(zRound(8.dp)).clickable { onToggle() }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Eyebrow("$title · $count")
        FoldArrow(open)
    }
}

@Composable internal fun Eyebrow(text: String, color: Color = ZColor.Muted) {
    Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
}

// oneLine: ends in "…" instead of wrapping, for the detail line under a name.
@Composable internal fun MutedText(text: String, size: Int = 13, oneLine: Boolean = false) {
    val px = size.coerceAtLeast(12)   // nothing in the app is smaller than 12sp
    if (oneLine) Text(text, color = ZColor.Muted, fontSize = px.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    else Text(text, color = ZColor.Muted, fontSize = px.sp)
}

@Composable internal fun Meter(fraction: Float, color: Color = ZColor.Ink) {
    // Grows in from empty once when it first shows, then follows changes.
    var grown by remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { grown = true }
    val f by androidx.compose.animation.core.animateFloatAsState(if (grown) fraction.coerceIn(0f, 1f) else 0f,
        androidx.compose.animation.core.tween(if (noMotion()) 0 else 500, easing = ZEaseOut), label = "meter")
    Box(Modifier.fillMaxWidth().height(6.dp).clip(zRound(3.dp)).background(ZColor.Line)) {
        Box(Modifier.fillMaxWidth(f).height(6.dp)
            .clip(zRound(3.dp)).background(color))
    }
}

@Composable internal fun Fact(k: String, v: String, color: Color = ZColor.Ink) {
    Column {
        MutedText(k, 12)
        Text(v, color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable internal fun TonePill(text: String, fg: Color, bg: Color) {
    Box(Modifier.clip(zRound(10.dp)).background(bg).padding(horizontal = 8.dp, vertical = 3.dp)) {
        Text(text, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable internal fun Donut(segs: List<Pair<Color, Float>>, centerText: String, caption: String = "total",
                              dia: androidx.compose.ui.unit.Dp = 190.dp, ring: androidx.compose.ui.unit.Dp = 28.dp,
                              onSliceTap: (Int) -> Unit = {}) {
    Box(Modifier.size(dia), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier.size(dia).pointerInput(segs) {
                detectTapGestures { off ->
                    val cx = size.width / 2f; val cy = size.height / 2f
                    val ang = Math.toDegrees(atan2((off.y - cy).toDouble(), (off.x - cx).toDouble())).toFloat()
                    val a = (ang + 90f + 360f) % 360f
                    var acc = 0f
                    for (i in segs.indices) {
                        val sweep = segs[i].second * 360f
                        if (a >= acc && a < acc + sweep) { onSliceTap(i); break }
                        acc += sweep
                    }
                }
            }
        ) {
            val stroke = ring.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            drawArc(ZColor.Paper, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            var start = -90f
            segs.forEach { (color, frac) ->
                val sweep = frac * 360f
                drawArc(color, start, sweep, false, topLeft, arcSize, style = Stroke(stroke))
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centerText, color = ZColor.Ink, fontSize = if (centerText.length > 8) 15.sp else 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            MutedText(caption, 11)
        }
    }
}

// ---------- Payees ----------

// Squarified treemap in a 100 x 100 box: each value gets a block whose area matches its share.
internal data class TmCell(val idx: Int, val x: Float, val y: Float, val w: Float, val h: Float)
internal fun treemap(values: List<Double>): List<TmCell> {
    val total = values.sum()
    if (total <= 0.0) return emptyList()
    val areas = values.map { (it / total * 10000.0).toFloat() }
    val out = ArrayList<TmCell>()
    var x = 0f; var y = 0f; var w = 100f; var h = 100f
    var i = 0
    fun worst(row: List<Int>, sum: Float, side: Float): Float {
        var m = 0f
        row.forEach { r -> val a = areas[r]; val q = maxOf(side * side * a / (sum * sum), sum * sum / (side * side * a)); if (q > m) m = q }
        return m
    }
    while (i < areas.size) {
        val side = minOf(w, h)
        val row = ArrayList<Int>(); var sum = 0f; var best = Float.MAX_VALUE
        var k = i
        while (k < areas.size) {
            val cs = sum + areas[k]
            val wr = worst(row + k, cs, side)
            if (row.isNotEmpty() && wr > best) break
            row.add(k); sum = cs; best = wr; k++
        }
        i += row.size
        val thick = sum / side; var off = 0f
        if (w >= h) { row.forEach { r -> val hh = areas[r] / thick; out.add(TmCell(r, x, y + off, thick, hh)); off += hh }; x += thick; w -= thick }
        else { row.forEach { r -> val ww = areas[r] / thick; out.add(TmCell(r, x + off, y, ww, thick)); off += ww }; y += thick; h -= thick }
    }
    return out
}

@Composable internal fun Pill(text: String) {
    Box(
        Modifier.clip(zRound(8.dp)).background(ZColor.Paper)
            .border(1.dp, ZColor.Line, zRound(8.dp)).padding(horizontal = 7.dp, vertical = 2.dp),
    ) { Text(text, color = ZColor.InkSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
}

// ---------- Pace ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun AccountChips(options: List<String>, selected: String, onPick: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { a ->
            val sel = a == selected
            Row(
                Modifier.clip(zRound(20.dp)).background(if (sel) ZColor.Ink else ZColor.Card)
                    .border(1.dp, if (sel) ZColor.Ink else ZColor.Line, zRound(20.dp))
                    .clickable { onPick(a) }.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(22.dp).clip(zRound(11.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                    val logo = if (a == "All") null else bankLogoRes(a)
                    when {
                        a == "All" -> androidx.compose.material3.Icon(Icons.Rounded.AccountBalance, null, tint = ZColor.Ink, modifier = Modifier.size(14.dp))
                        logo != null -> androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(logo), null, modifier = Modifier.size(16.dp))
                        else -> Text(a.take(1).uppercase(), color = bankColor(a), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.width(7.dp))
                Text(accountLabel(a), color = if (sel) ZColor.Paper else ZColor.Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

// ---------- Trends ----------

// A screen tab: a bright icon on a round tile (same look as the category icons), then the name and an optional
// count (not shown: tabs carry only an icon and a name). The chosen tab takes a soft wash of its own icon colour with a matching outline.
@Composable internal fun IconTab(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, light: Long, dark: Long,
                                 selected: Boolean, count: Int = 0, compact: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) =
    IconTab(icon, label, Color(if (ZTheme.dark) dark else light), selected, count, compact, modifier, onClick)

@Composable internal fun IconTab(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: Color,
                                 selected: Boolean, count: Int = 0, compact: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val bg = if (selected) tint.copy(alpha = if (ZTheme.dark) 0.22f else 0.14f) else ZColor.Card
    val border = if (selected) tint else ZColor.Line
    val tileSize = if (compact) 24.dp else 28.dp
    val gap = if (compact) 6.dp else 7.dp
    val endPad = if (compact) 10.dp else 12.dp
    val fit = LocalTabFit.current
    // Outside a tab row (a scrolling list of choices) there is room for the whole name.
    if (fit == null) {
        Row(
            modifier.clip(zRound(22.dp)).background(bg)
                .border(if (selected) 1.5.dp else 1.dp, border, zRound(22.dp))
                .clickable { onClick() }.padding(start = 4.dp, end = endPad, top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(tileSize).clip(zIconShape()).background(ZColor.Tile), contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(icon, null, tint = tint, modifier = Modifier.size(if (compact) 16.dp else 18.dp))
            }
            Spacer(Modifier.width(gap))
            Text(label, color = if (selected) ZColor.Ink else ZColor.Muted, fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, softWrap = false)
        }
        return
    }
    // In a tab row the name is measured before it is drawn (in bold, so choosing a tab never makes it longer), at
    // the tab's real width: the row then picks one text size, and drops the round icons if a name can't otherwise fit.
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier.clip(zRound(22.dp)).background(bg)
            .border(if (selected) 1.5.dp else 1.dp, border, zRound(22.dp))
            .clickable { onClick() },
    ) {
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val density = androidx.compose.ui.platform.LocalDensity.current
        val tabWidth = constraints.maxWidth
        val sizes = remember(label, tabWidth, density) {
            fun widthAt(sp: Float) = measurer.measure(androidx.compose.ui.text.AnnotatedString(label),
                style = androidx.compose.ui.text.TextStyle(fontSize = sp.sp, fontWeight = FontWeight.SemiBold),
                softWrap = false, maxLines = 1).size.width
            with(density) {
                val withIcon = tabWidth - (4.dp + tileSize + gap + endPad).roundToPx()
                val plain = tabWidth - (endPad * 2).roundToPx()
                TabFit.largestFitting(TabFit.WITH_ICON, withIcon, ::widthAt) to TabFit.largestFitting(TabFit.PLAIN, plain, ::widthAt)
            }
        }
        androidx.compose.runtime.SideEffect { fit.report(label, sizes.first, sizes.second) }
        val showIcon = fit.iconsOn
        Row(
            Modifier.fillMaxWidth().padding(start = if (showIcon) 4.dp else endPad, end = endPad, top = 4.dp, bottom = 4.dp)
                .heightIn(min = tileSize),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showIcon) {
                Box(Modifier.size(tileSize).clip(zIconShape()).background(ZColor.Tile), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.Icon(icon, null, tint = tint, modifier = Modifier.size(if (compact) 16.dp else 18.dp))
                }
                Spacer(Modifier.width(gap))
            }
            Text(label, color = if (selected) ZColor.Ink else ZColor.Muted, fontSize = fit.size.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, softWrap = false,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
    }
}


// A category as an icon pill: its own icon and colour, the same as everywhere else in the app.
@Composable internal fun CatTab(cat: String, selected: Boolean, onClick: () -> Unit) {
    val icon = CatIcons.forCategory(cat)
    IconTab(icon ?: Icons.AutoMirrored.Rounded.Label, if (icon == null) customLabel(cat) else cat, catColor(cat), selected, onClick = onClick)
}

// What a payment is, other than a spending category: the same icons and colours as the Needs-you answers.
internal fun kindStyle(kind: String): Triple<androidx.compose.ui.graphics.vector.ImageVector, Long, Long> = when (kind) {
        "spending" -> Triple(Icons.Rounded.NorthEast, 0xFFFF6B1A, 0xFFFF8A3D)
        "income" -> Triple(Icons.Rounded.SouthWest, 0xFF22B455, 0xFF3DD171)
        "transfer" -> Triple(Icons.Rounded.SwapHoriz, 0xFF0D9488, 0xFF2DD4BF)
        "cardbill" -> Triple(Icons.Rounded.CreditCard, 0xFF2563EB, 0xFF60A5FA)
        "lent" -> Triple(Icons.AutoMirrored.Rounded.Send, 0xFF3B82F6, 0xFF60A5FA)
        "borrowed" -> Triple(Icons.Rounded.MoveToInbox, 0xFF8B5CF6, 0xFFA78BFA)
        "split" -> Triple(Icons.AutoMirrored.Rounded.CallSplit, 0xFFC026D3, 0xFFE879F9)
        "refund" -> Triple(Icons.AutoMirrored.Rounded.Undo, 0xFF16A34A, 0xFF4ADE80)
        "new" -> Triple(Icons.Rounded.Add, 0xFFA8845A, 0xFFC9B59C)
        else -> Triple(Icons.Rounded.Block, 0xFF64748B, 0xFF94A3B8)
}

@Composable internal fun KindTab(kind: String, label: String, selected: Boolean, onClick: () -> Unit) {
    val (icon, light, dark) = kindStyle(kind)
    IconTab(icon, label, light, dark, selected, onClick = onClick)
}

// A choice in a grid: round icon over a short name, three to a row, all the same size.
internal class Pick(val icon: androidx.compose.ui.graphics.vector.ImageVector, val label: String, val tint: Color, val selected: Boolean, val onClick: () -> Unit)

@Composable internal fun kindPick(kind: String, label: String, selected: Boolean, onClick: () -> Unit): Pick {
    val (icon, light, dark) = kindStyle(kind)
    return Pick(icon, label, Color(if (ZTheme.dark) dark else light), selected, onClick)
}

@Composable internal fun catPick(cat: String, selected: Boolean, onClick: () -> Unit): Pick {
    val icon = CatIcons.forCategory(cat)
    return Pick(icon ?: Icons.AutoMirrored.Rounded.Label, if (icon == null) customLabel(cat) else cat, catColor(cat), selected, onClick)
}

// One short list instead of many tabs: a search box, then rows of icon and name under small headings. It shows about five
// rows and scrolls; the chosen one carries a tick.
@Composable internal fun PickList(sections: List<Pair<String, List<Pick>>>) {
    var q by remember { mutableStateOf("") }
    val f = q.trim().lowercase()
    Column(Modifier.fillMaxWidth().clip(zRound(18.dp)).background(ZColor.Tile).border(1.dp, ZColor.Line, zRound(18.dp))) {
        androidx.compose.foundation.text.BasicTextField(
            value = q, onValueChange = { q = it }, singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(color = ZColor.Ink, fontSize = 15.sp),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(ZColor.Accent),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            decorationBox = { inner ->
                if (q.isEmpty()) Text(stringResource(R.string.pick_search), color = ZColor.Muted, fontSize = 15.sp)
                inner()
            },
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(ZColor.Line))
        Column(Modifier.fillMaxWidth().heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
            var any = false
            sections.forEach { (title, items) ->
                val shown = items.filter { f.isEmpty() || it.label.lowercase().contains(f) }
                if (shown.isNotEmpty()) {
                    any = true
                    Text(title.uppercase(), color = ZColor.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 4.dp))
                    shown.forEach { p ->
                        Row(
                            Modifier.fillMaxWidth().background(if (p.selected) p.tint.copy(alpha = if (ZTheme.dark) 0.22f else 0.13f) else Color.Transparent)
                                .clickable { p.onClick() }.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(30.dp).zCard(CircleShape), contentAlignment = Alignment.Center) {
                                androidx.compose.material3.Icon(p.icon, null, tint = p.tint, modifier = Modifier.size(17.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(p.label, color = ZColor.Ink, fontSize = 15.sp, fontWeight = if (p.selected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            if (p.selected) ZGlyph("✓", color = p.tint, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            if (!any) Text(stringResource(R.string.pick_nothing), color = ZColor.Muted, fontSize = 14.sp, modifier = Modifier.padding(14.dp))
        }
    }
}

// A row of tabs that always stays one line: the tabs share the width equally (each passes Modifier.weight(1f)).
@Composable internal fun TabRowWrap(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    // All tabs in the row use one text size: if any name needs to shrink to fit, they all shrink together.
    val fit = remember { TabFit() }
    androidx.compose.runtime.CompositionLocalProvider(LocalTabFit provides fit) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { content() }
    }
}

// What every tab in one row can fit: the largest text size with its round icon (null when even the smallest is too
// big) and without it. The row keeps the icons only if every name fits with them, and uses the smallest size of the
// chosen layout for all its tabs, so the row stays even.
internal class TabFit {
    private val fits = androidx.compose.runtime.mutableStateMapOf<String, Pair<Float?, Float?>>()
    fun report(label: String, withIcon: Float?, plain: Float?) { if (fits[label] != (withIcon to plain)) fits[label] = withIcon to plain }
    val iconsOn: Boolean get() = fits.values.all { it.first != null }
    val size: Float get() = (if (iconsOn) fits.values.mapNotNull { it.first } else fits.values.map { it.second ?: MIN }).minOrNull() ?: MAX

    companion object {
        const val MAX = 13f
        const val MIN = 9f
        val WITH_ICON = listOf(13f, 12.5f, 12f, 11.5f, 11f)
        val PLAIN = listOf(13f, 12.5f, 12f, 11.5f, 11f, 10.5f, 10f, 9.5f, 9f)
        /** The largest of [sizes] whose text width ([widthAt], in pixels) fits in [room] pixels, or null. */
        fun largestFitting(sizes: List<Float>, room: Int, widthAt: (Float) -> Int): Float? = sizes.firstOrNull { widthAt(it) <= room }
    }
}
internal val LocalTabFit = androidx.compose.runtime.compositionLocalOf<TabFit?> { null }

// A round answer button: a bright icon in a circle with its word underneath (used for the Needs-you answers,
// so all five fit in one row).
@Composable internal fun ActionCircle(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, light: Long, dark: Long,
                                      selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val tint = Color(if (ZTheme.dark) dark else light)
    Column(modifier.clip(zRound(14.dp)).clickable { onClick() }.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(if (selected) tint.copy(alpha = if (ZTheme.dark) 0.22f else 0.14f) else ZColor.Tile)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) tint else ZColor.Line, CircleShape), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(6.dp))
        FitText(label, if (selected) ZColor.Ink else ZColor.InkSoft, 12f, if (selected) FontWeight.SemiBold else FontWeight.Medium)
    }
}

// One line of text that shrinks a little until it fits, so a tab or button name is never cut off ("Acc…").
@Composable internal fun FitText(text: String, color: Color, size: Float, weight: FontWeight, modifier: Modifier = Modifier, minSize: Float = 9f) {
    var fs by remember(text, size) { mutableStateOf(size) }
    var ready by remember(text, size) { mutableStateOf(false) }
    Text(text, color = color, fontSize = fs.sp, fontWeight = weight, maxLines = 1, softWrap = false,
        modifier = modifier.drawWithContent { if (ready) drawContent() },
        onTextLayout = { r -> if (r.hasVisualOverflow && fs > minSize) fs -= 0.5f else ready = true },
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
}

// A date picker in Zelu's own colours (whatever theme you chose), opened on [current] (YYYY-MM-DD). Asking only records
// the request; DatePickHost, drawn once on the main screen, shows it, so it can be called from any click.
@Suppress("UNUSED_PARAMETER")
internal fun pickDate(context: android.content.Context, current: String, onPick: (String) -> Unit) {
    DatePick.request = current to onPick
}

/** The same for a time of day, in minutes after midnight (9:30 PM is 1290). */
internal fun pickTime(minutes: Int, onPick: (Int) -> Unit) { TimePick.request = minutes to onPick }

internal object TimePick {
    var request: Pair<Int, (Int) -> Unit>? by mutableStateOf(null)
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable internal fun TimePickHost() {
    val req = TimePick.request ?: return
    val state = androidx.compose.material3.rememberTimePickerState(initialHour = req.first / 60, initialMinute = req.first % 60, is24Hour = false)
    val colors = androidx.compose.material3.TimePickerDefaults.colors(
        clockDialColor = ZColor.Tile, clockDialSelectedContentColor = ZColor.AccentInk, clockDialUnselectedContentColor = ZColor.Ink,
        selectorColor = ZColor.Accent, containerColor = ZColor.Card,
        periodSelectorBorderColor = ZColor.Line, periodSelectorSelectedContainerColor = ZColor.Accent,
        periodSelectorUnselectedContainerColor = ZColor.Card, periodSelectorSelectedContentColor = ZColor.AccentInk,
        periodSelectorUnselectedContentColor = ZColor.Ink,
        timeSelectorSelectedContainerColor = ZColor.Accent, timeSelectorUnselectedContainerColor = ZColor.Tile,
        timeSelectorSelectedContentColor = ZColor.AccentInk, timeSelectorUnselectedContentColor = ZColor.Ink,
    )
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { TimePick.request = null },
        containerColor = ZColor.Card, shape = zRound(20.dp), tonalElevation = 0.dp,
        confirmButton = { androidx.compose.material3.TextButton(onClick = {
            val onPick = req.second; TimePick.request = null; onPick(state.hour * 60 + state.minute)
        }) { Text(stringResource(R.string.ok_word), color = ZColor.Accent, fontWeight = FontWeight.SemiBold) } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = { TimePick.request = null }) { Text(stringResource(R.string.cancel), color = ZColor.Muted) } },
        text = { androidx.compose.material3.TimePicker(state = state, colors = colors) },
    )
}

internal object DatePick {
    var request: Pair<String, (String) -> Unit>? by mutableStateOf(null)
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable internal fun DatePickHost() {
    val req = DatePick.request ?: return
    val utc = java.util.TimeZone.getTimeZone("UTC")
    val start = remember(req) {
        val p = req.first.split("-")
        java.util.Calendar.getInstance(utc).apply {
            clear()
            try { set(p[0].toInt(), p[1].toInt() - 1, p[2].toInt()) } catch (_: Exception) { timeInMillis = System.currentTimeMillis() }
        }.timeInMillis
    }
    val state = androidx.compose.material3.rememberDatePickerState(initialSelectedDateMillis = start)
    // A tick when a day is picked or the month changes (not when the dialog first opens).
    val tickView = androidx.compose.ui.platform.LocalView.current
    val firstPick = remember { mutableStateOf(true) }
    androidx.compose.runtime.LaunchedEffect(state.selectedDateMillis, state.displayedMonthMillis) {
        if (firstPick.value) firstPick.value = false else pickerTick(tickView)
    }
    val colors = androidx.compose.material3.DatePickerDefaults.colors(
        containerColor = ZColor.Card, titleContentColor = ZColor.Muted, headlineContentColor = ZColor.Ink,
        weekdayContentColor = ZColor.Muted, subheadContentColor = ZColor.Muted, navigationContentColor = ZColor.Ink,
        yearContentColor = ZColor.Ink, currentYearContentColor = ZColor.Accent,
        selectedYearContentColor = ZColor.AccentInk, selectedYearContainerColor = ZColor.Accent,
        dayContentColor = ZColor.Ink, selectedDayContentColor = ZColor.AccentInk, selectedDayContainerColor = ZColor.Accent,
        todayContentColor = ZColor.Accent, todayDateBorderColor = ZColor.Accent, dividerColor = ZColor.Line,
    )
    fun done() {
        val ms = state.selectedDateMillis
        val onPick = req.second
        DatePick.request = null
        if (ms != null) {
            val c = java.util.Calendar.getInstance(utc).apply { timeInMillis = ms }
            onPick("%04d-%02d-%02d".format(c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1, c.get(java.util.Calendar.DAY_OF_MONTH)))
        }
    }
    androidx.compose.material3.DatePickerDialog(
        onDismissRequest = { DatePick.request = null },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { done() }) { Text(stringResource(R.string.ok_word), color = ZColor.Accent, fontWeight = FontWeight.SemiBold) } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = { DatePick.request = null }) { Text(stringResource(R.string.cancel), color = ZColor.Muted) } },
        colors = colors,
    ) { androidx.compose.material3.DatePicker(state = state, colors = colors) }
}

// Opens another app's screen (email, share, settings) from any context. The AppState's context is the application,
// not a screen, and Android starts a screen from there only as a new task.
internal fun android.content.Context.startScreen(intent: android.content.Intent) =
    startActivity(if (this is android.app.Activity) intent else intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))

// Shown in the top bar while new messages are read: a pulsing green dot and one word. Holds still with animations off.
@Composable internal fun CheckingPill() {
    val a = 1f   // a steady dot: no looping pulse
    Row(Modifier.zCard(zRound(12.dp), outline = true)
        .spoken(stringResource(R.string.checking_for_new_payments)).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).graphicsLayer { alpha = a }.clip(androidx.compose.foundation.shape.CircleShape).background(ZColor.Income))
        Spacer(Modifier.width(5.dp))
        Text(stringResource(R.string.checking_short), color = ZColor.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Unspoken)
    }
}

// ---- Dialog windows and the phone's bottom bar ----
// Some phones place a dialog window lower than the screen (by about the status bar's height) and tell it nothing about
// the system bars, so anything at its bottom ends up under the gesture handle or the 3-button bar, or off the screen.
// Rather than trust the dialog's insets, the gap is measured: where the dialog's full-size box really ends on screen,
// against where the bottom bar starts on the app's own screen (whose insets are right).

private fun android.content.Context.findActivity(): android.app.Activity? {
    var c: android.content.Context? = this
    while (c is android.content.ContextWrapper) { if (c is android.app.Activity) return c; c = c.baseContext }
    return null
}

/** Space to leave at the bottom of a dialog; set by [measureBarGap]. */
internal class BarGap { var value by mutableStateOf(0.dp) }

@Composable internal fun rememberBarGap(): BarGap = remember { BarGap() }

/** Put on the full-size box at the root of a Dialog. */
internal fun Modifier.measureBarGap(gap: BarGap): Modifier = composed {
    val view = androidx.compose.ui.platform.LocalView.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val screen = remember(view) { view.context.findActivity()?.window?.decorView }
    this.then(Modifier.onGloballyPositioned { c ->
        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        val bottom = loc[1] + c.positionInRoot().y.toInt() + c.size.height
        val navType = androidx.core.view.WindowInsetsCompat.Type.navigationBars()
        val barTop = if (screen != null) {
            val sl = IntArray(2)
            screen.getLocationOnScreen(sl)
            val nav = androidx.core.view.ViewCompat.getRootWindowInsets(screen)?.getInsets(navType)?.bottom ?: 0
            sl[1] + screen.height - nav
        } else {
            val nav = androidx.core.view.ViewCompat.getRootWindowInsets(view)?.getInsets(navType)?.bottom ?: 0
            loc[1] + c.positionInRoot().y.toInt() + c.size.height - nav
        }
        val dp = with(density) { maxOf(0, bottom - barTop).toDp() }
        if (dp != gap.value) gap.value = dp
    })
}

/** For a full-screen page in a Dialog: measures and pads its bottom so it ends above the phone's bottom bar. */
internal fun Modifier.padBarGap(): Modifier = composed {
    val gap = rememberBarGap()
    measureBarGap(gap).padding(bottom = gap.value)
}

/** What a money box keeps of what was typed: digits and one decimal point with at most two places. */
internal fun moneyInput(v: String): String {
    val d = v.filter { it.isDigit() || it == '.' }
    val i = d.indexOf('.')
    return if (i < 0) d else d.substring(0, i + 1) + d.substring(i + 1).replace(".", "").take(2)
}

/** A small symbol drawn as a Material icon, sized like the text it sits in: ✓ check, ✕ close, ‹ back, › open, ▾ expand,
 *  ⋯/⋮ more, ＋ add, ⓘ info. One icon for each meaning, the same set as the bottom bar and menu. */
@Composable internal fun ZGlyph(sym: String, color: Color = ZColor.Ink, fontSize: androidx.compose.ui.unit.TextUnit = 16.sp,
                                @Suppress("UNUSED_PARAMETER") fontWeight: FontWeight? = null, modifier: Modifier = Modifier) {
    val icon = when (sym) {
        "✓" -> androidx.compose.material.icons.Icons.Rounded.Check
        "✕" -> androidx.compose.material.icons.Icons.Rounded.Close
        "‹" -> androidx.compose.material.icons.Icons.AutoMirrored.Rounded.ArrowBack
        "›" -> androidx.compose.material.icons.Icons.AutoMirrored.Rounded.KeyboardArrowRight
        "▾" -> androidx.compose.material.icons.Icons.Rounded.ExpandMore
        "▴" -> androidx.compose.material.icons.Icons.Rounded.ExpandLess
        "⇄" -> androidx.compose.material.icons.Icons.Rounded.SyncAlt
        "↙" -> androidx.compose.material.icons.Icons.AutoMirrored.Rounded.CallReceived
        "↗" -> androidx.compose.material.icons.Icons.AutoMirrored.Rounded.CallMade
        "⋯", "⋮" -> androidx.compose.material.icons.Icons.Rounded.MoreVert
        "＋" -> androidx.compose.material.icons.Icons.Rounded.Add
        else -> androidx.compose.material.icons.Icons.Rounded.Info
    }
    val px = with(androidx.compose.ui.platform.LocalDensity.current) { (if (fontSize.isSp) fontSize.toDp() else 16.dp) * 1.3f }
    androidx.compose.material3.Icon(icon, null, tint = color, modifier = modifier.size(px))
}

// Light/dark toggle: shows a moon in light mode and a sun in dark mode. Saves like the menu's Dark theme switch.
private val PhSun by lazy { PhIcon(phVec("SunTone", "M184,128a56,56,0,1,1-56-56A56,56,0,0,1,184,128Z"), phVec("SunLine", "M120,40V16a8,8,0,0,1,16,0V40a8,8,0,0,1-16,0Zm72,88a64,64,0,1,1-64-64A64.07,64.07,0,0,1,192,128Zm-16,0a48,48,0,1,0-48,48A48.05,48.05,0,0,0,176,128ZM58.34,69.66A8,8,0,0,0,69.66,58.34l-16-16A8,8,0,0,0,42.34,53.66Zm0,116.68-16,16a8,8,0,0,0,11.32,11.32l16-16a8,8,0,0,0-11.32-11.32ZM192,72a8,8,0,0,0,5.66-2.34l16-16a8,8,0,0,0-11.32-11.32l-16,16A8,8,0,0,0,192,72Zm5.66,114.34a8,8,0,0,0-11.32,11.32l16,16a8,8,0,0,0,11.32-11.32ZM48,128a8,8,0,0,0-8-8H16a8,8,0,0,0,0,16H40A8,8,0,0,0,48,128Zm80,80a8,8,0,0,0-8,8v24a8,8,0,0,0,16,0V216A8,8,0,0,0,128,208Zm112-88H216a8,8,0,0,0,0,16h24a8,8,0,0,0,0-16Z")) }
private val PhMoon by lazy { PhIcon(phVec("MoonTone", "M227.89,147.89A96,96,0,1,1,108.11,28.11,96.09,96.09,0,0,0,227.89,147.89Z"), phVec("MoonLine", "M233.54,142.23a8,8,0,0,0-8-2,88.08,88.08,0,0,1-109.8-109.8,8,8,0,0,0-10-10,104.84,104.84,0,0,0-52.91,37A104,104,0,0,0,136,224a103.09,103.09,0,0,0,62.52-20.88,104.84,104.84,0,0,0,37-52.91A8,8,0,0,0,233.54,142.23ZM188.9,190.34A88,88,0,0,1,65.66,67.11a89,89,0,0,1,31.4-26A106,106,0,0,0,96,56,104.11,104.11,0,0,0,200,160a106,106,0,0,0,14.92-1.06A89,89,0,0,1,188.9,190.34Z")) }

@Composable fun ThemeToggle(modifier: Modifier = Modifier) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val ic = if (ZTheme.dark) PhSun else PhMoon
    Box(modifier.size(48.dp).clip(CircleShape).background(ZColor.Card)
        .clickable {
            ZTheme.dark = !ZTheme.dark
            ctx.getSharedPreferences("zelu_theme", android.content.Context.MODE_PRIVATE).edit().putBoolean("dark", ZTheme.dark).apply()
        }.buttonLabel(if (ZTheme.dark) "Light theme" else "Dark theme"),
        contentAlignment = Alignment.Center) {
        Box(Modifier.size(22.dp)) {
            androidx.compose.material3.Icon(ic.tone, null, Modifier.fillMaxSize(), tint = ZColor.Ink.copy(alpha = 0.2f))
            androidx.compose.material3.Icon(ic.line, null, Modifier.fillMaxSize(), tint = ZColor.Ink)
        }
    }
}
