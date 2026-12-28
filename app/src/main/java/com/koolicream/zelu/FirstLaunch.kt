package com.koolicream.zelu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// First launch: the launch mark turns into a gold coin, and that same coin carries you through your name, the day your
// month starts, messages and reminders. Plain white (or black) pages; the gold coin is the only colour, and the Zelu
// icon keeps its own colours.

private object Fl {
    val dark get() = ZTheme.dark
    val page get() = if (dark) Color.Black else Color.White
    val ink get() = if (dark) Color(0xFFF5F5F5) else Color(0xFF111111)
    val soft get() = if (dark) Color(0xFFA1A1A6) else Color(0xFF6B6B6B)
    val bubble get() = if (dark) Color(0xFF1C1C1E) else Color(0xFFF2F2F2)
    val card get() = if (dark) Color(0xFF2C2C2E) else Color.White
    val income get() = if (dark) Color(0xFF4CC38A) else Color(0xFF16A34A)
}

private fun cl(t: Float) = t.coerceIn(0f, 1f)
private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun out(t: Float) = 1f - (1f - t) * (1f - t) * (1f - t)
private fun io(t: Float) = if (t < .5f) 4f * t * t * t else 1f - (-2f * t + 2f).let { it * it * it } / 2f

// With Android's animations turned off, every scene jumps straight to its finished picture.
@Composable private fun motionOff(): Boolean {
    val cr = LocalContext.current.contentResolver
    return remember { android.provider.Settings.Global.getFloat(cr, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

// A clock for a scene: runs from 0 to total ms once.
@Composable private fun sceneClock(total: Float, key: Any = Unit): Float {
    val off = motionOff()
    val t = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { if (off) t.snapTo(total) else t.animateTo(total, tween(total.toInt(), easing = LinearEasing)) }
    return t.value
}

// ---- the coin ----------------------------------------------------------------------------------------------------

private val GOLD = listOf(Color(0xFFBE8C34), Color(0xFFF6DA92), Color(0xFFC9963F), Color(0xFFFFF1C2), Color(0xFFA8752A),
    Color(0xFFE9BE6A), Color(0xFFBE8C34))

private fun DrawScope.markPath(k: Float, cx: Float, cy: Float, p: FloatArray, dx: Float = 0f, dy: Float = 0f) = Path().apply {
    moveTo((p[0] - 36f) * k + cx + dx, (p[1] - 36f) * k + cy + dy)
    for (j in 2 until p.size step 2) lineTo((p[j] - 36f) * k + cx + dx, (p[j + 1] - 36f) * k + cy + dy)
}

/** The Zelu mark on its own brown tile, centred at c, side s. */
private fun DrawScope.zeluTile(c: Offset, s: Float, alpha: Float = 1f) {
    drawRoundRect(Brush.verticalGradient(listOf(Color(ZeluMark.TOP), Color(ZeluMark.BOTTOM)), c.y - s / 2, c.y + s / 2),
        Offset(c.x - s / 2, c.y - s / 2), Size(s, s), CornerRadius(s * .24f), alpha = alpha)
    val k = s / 72f
    ZeluMark.LINES.forEach { (col, p) ->
        drawPath(markPath(k, c.x, c.y, p), Color(col), alpha = alpha,
            style = Stroke(ZeluMark.STROKE * k, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** A minted gold face: brushed gold, lathe rings, milled rim, the Zelu mark raised out of it, light moving with the turn. */
private fun DrawScope.coinFace(c: Offset, r: Float, light: Float, turn: Float) {
    drawCircle(Brush.sweepGradient(GOLD, c), r, c)
    for (i in 1..9) drawCircle(Color(0x18FFF0C8), r * (.18f + i * .07f), c, style = Stroke(.8f))
    drawCircle(Color(0xFFD6A448), r * .93f, c, style = Stroke(r * .12f))
    for (i in 0 until 60) {
        val a = i / 60f * 2f * PI.toFloat()
        drawLine(if (i % 2 == 0) Color(0x66502E08) else Color(0x66FFECB4),
            Offset(c.x + cos(a) * r * .88f, c.y + sin(a) * r * .88f), Offset(c.x + cos(a) * r * .99f, c.y + sin(a) * r * .99f), max(.8f, r * .03f))
    }
    val k = r * .62f / 21f
    val st = Stroke(ZeluMark.STROKE * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
    ZeluMark.LINES.forEach { (_, p) -> drawPath(markPath(k, c.x, c.y, p, r * .03f, r * .035f), Color(0xA6462806), style = st) }
    ZeluMark.LINES.forEach { (_, p) -> drawPath(markPath(k, c.x, c.y, p, -r * .025f, -r * .025f), Color(0xD9FFF6D6), style = st) }
    val sg = Brush.verticalGradient(listOf(Color(0xFFF0C870), Color(0xFFB07A28)), c.y - r * .5f, c.y + r * .5f)
    ZeluMark.LINES.forEach { (_, p) -> drawPath(markPath(k, c.x, c.y, p), sg, style = st) }
    val hx = sin(turn * 1.3f) * r
    drawCircle(Brush.linearGradient(listOf(Color.Transparent, Color(0x47FFFFF0), Color.Transparent),
        Offset(c.x + hx - r * .6f, c.y - r), Offset(c.x + hx + r * .6f, c.y + r)), r, c)
    if (light < 1f) drawCircle(Color.Black, r, c, alpha = (1f - light) * .45f)
    drawCircle(Color(0xB3462C0A), r - .5f, c, style = Stroke(1f))
}

/** The coin turning about its upright axis (spinV) or its flat axis (flip), with its milled edge showing as it turns. */
private fun DrawScope.coin(c: Offset, r: Float, angle: Float, upright: Boolean = true, alpha: Float = 1f) {
    val co = cos(angle); val si = sin(angle); val s = max(.03f, abs(co)); val edge = abs(si) * r * .26f
    drawContext.canvas.saveLayer(androidx.compose.ui.geometry.Rect(c.x - r * 1.4f, c.y - r * 1.4f, c.x + r * 1.4f, c.y + r * 1.4f),
        androidx.compose.ui.graphics.Paint().apply { this.alpha = alpha })
    if (!Fl.dark) drawOval(Color(0x2E1E1408), Offset(c.x - r * .8f, c.y + r + 4f), Size(r * 1.6f, 8f))
    val off = if (co >= 0) -edge / 2 else edge / 2
    if (upright) {
        drawOval(Color(0xFF7A5418), Offset(c.x - r * s + off * 2, c.y - r), Size(2 * r * s, 2 * r))
        drawRect(Brush.verticalGradient(listOf(Color(0xFF4A2E08), Color(0xFFFFF1C2), Color(0xFF3A2406)), c.y - r, c.y + r),
            Offset(c.x - abs(off), c.y - r), Size(abs(off) * 2 + .5f, 2 * r))
        scale(s, 1f, Offset(c.x - off, c.y)) { coinFace(Offset(c.x - off, c.y), r, .62f + .38f * s, angle) }
    } else {
        drawOval(Color(0xFF7A5418), Offset(c.x - r, c.y - r * s - off * 2), Size(2 * r, 2 * r * s))
        drawRect(Brush.horizontalGradient(listOf(Color(0xFF5A3A10), Color(0xFFF0CF80), Color(0xFF5A3A10)), c.x - r, c.x + r),
            Offset(c.x - r, c.y - abs(off)), Size(2 * r, abs(off) * 2 + .5f))
        scale(1f, s, Offset(c.x, c.y + off)) { coinFace(Offset(c.x, c.y + off), r, .62f + .38f * s, angle) }
    }
    drawContext.canvas.restore()
}

@Composable private fun FlButton(text: String, alpha: Float = 1f, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(52.dp).graphicsLayer { this.alpha = alpha }.clip(RoundedCornerShape(26.dp))
        .background(Fl.ink).clickable(enabled = alpha > .5f) { onClick() }, contentAlignment = Alignment.Center) {
        Text(text, color = Fl.page, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable private fun FlQuiet(text: String, alpha: Float = 1f, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().heightIn(min = 44.dp).graphicsLayer { this.alpha = alpha }.clickable(enabled = alpha > .5f) { onClick() },
        contentAlignment = Alignment.Center) { Text(text, color = Fl.soft, fontSize = 15.sp) }
}

// ---- 1. launch: mark draws in, turns into the coin, is tossed and lands back as the icon ---------------------------

@Composable internal fun FlIntro(onDone: () -> Unit) {
    // Timeline (ms): mark draws in 0-1900, turns into the coin 1900-2350, one real toss 2350-FLY_END, spring landing,
    // then it flips back into the icon. A tap anywhere runs the rest at four times the speed, from where it is.
    val FLIP = 1900f; val TOSS = 2350f; val FLY = 1500f; val LAND = TOSS + FLY; val SETTLE = 420f; val TURN = 300f
    val total = LAND + SETTLE + TURN
    val off = motionOff()
    val clock = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        if (off) clock.snapTo(total) else clock.animateTo(total, tween(total.toInt(), easing = LinearEasing))
        onDone()
    }
    val ms = clock.value
    LaunchedEffect(ms >= LAND) { if (ms >= LAND && !off) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    val gold = if (Fl.dark) Color(0xFFF2C27A) else Color(0xFFC98E3F)
    val measurer = rememberTextMeasurer()
    Canvas(Modifier.fillMaxSize().background(Fl.page).pointerInput(Unit) {
        detectTapGestures {
            val left = total - clock.value
            if (left > 0f) scope.launch { clock.animateTo(total, tween((left / 4f).toInt(), easing = LinearEasing)) }
        }
    }) {
        fun part(st: Float, l: Float) = androidx.compose.animation.core.FastOutSlowInEasing.transform(cl((ms - st) / l))
        val mid = Offset(size.width / 2, size.height / 2 - 30.dp.toPx())
        val mark = 92.dp.toPx(); val k = mark / 72f
        val home = Offset(size.width / 2, 108.dp.toPx())                // where the name screen's icon sits (Skip row 44, gap 32, half the icon 32)
        val small = 32.dp.toPx()
        if (ms < FLIP) {
            val tileIn = part(820f, 460f)
            if (tileIn > 0f) drawRoundRect(Brush.verticalGradient(listOf(Color(ZeluMark.TOP), Color(ZeluMark.BOTTOM)), mid.y - mark / 2, mid.y + mark / 2),
                Offset(mid.x - mark / 2, mid.y - mark / 2), Size(mark, mark), CornerRadius(mark * .24f), alpha = tileIn)
            val from = listOf(Offset(-1.1f, .55f), Offset(1.15f, -.45f), Offset(.95f, 1f))
            ZeluMark.LINES.forEachIndexed { i, (col, p) ->
                val a = part(60f + i * 200f, 760f); if (a <= 0f) return@forEachIndexed
                drawPath(markPath(k, mid.x, mid.y, p, from[i].x * mark * (1 - a), from[i].y * mark * (1 - a)), Color(col),
                    alpha = min(1f, a * 2.2f), style = Stroke(ZeluMark.STROKE * k, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        } else if (ms < TOSS) {
            val a = io(cl((ms - FLIP) / (TOSS - FLIP))) * PI.toFloat(); val sy = max(.03f, abs(cos(a)))
            if (a < PI / 2) scale(1f, sy, mid) { zeluTile(mid, mark) } else coin(mid, mark / 2, a, upright = false)
        } else if (ms < LAND) {
            // One throw under gravity: up past the top of the screen, slowing, then down onto the icon's spot.
            // Rise h above the start, fall d from the top; g is chosen so the whole flight takes FLY ms.
            val h = mid.y + mark * 1.2f; val d = h + (home.y - mid.y)
            val tUp = FLY * kotlin.math.sqrt(h) / (kotlin.math.sqrt(h) + kotlin.math.sqrt(d))
            val g = 2f * h / (tUp * tUp); val v0 = g * tUp
            val t = ms - TOSS; val y = mid.y - (v0 * t - g * t * t / 2f)
            val u = t / FLY
            val r = lerp(mark / 2, small, cl((t - tUp) / (FLY - tUp)))
            val spin = PI.toFloat() + 8f * PI.toFloat() * (1f - (1f - u) * (1f - u))      // fast off the hand, slower as it falls
            coin(Offset(mid.x, y), r, spin, upright = false)
        } else {
            // Lands on a spring (a small bounce), then turns back into the icon.
            val t = (ms - LAND) / 1000f; val w = 22f; val z = .8f
            val bounce = if (ms < LAND + SETTLE) -small * .35f * exp(-z * w * t) * sin(w * kotlin.math.sqrt(1 - z * z) * t) else 0f
            val c = Offset(home.x, home.y + bounce)
            val turn = io(cl((ms - LAND - SETTLE) / TURN))
            val a = PI.toFloat() + turn * PI.toFloat(); val sy = max(.03f, abs(cos(a)))
            if (turn > .5f) scale(1f, sy, c) { zeluTile(c, small * 2) } else coin(c, small, a, upright = false)
        }
        val n = part(1150f, 460f) * (1f - cl((ms - FLIP + 50f) / 200f))
        if (n > 0f) {
            val ze = measurer.measure("Ze", TextStyle(fontSize = 40.sp, fontWeight = FontWeight.SemiBold, color = Fl.ink))
            val lu = measurer.measure("lu", TextStyle(fontSize = 40.sp, fontWeight = FontWeight.SemiBold, color = gold))
            val w = ze.size.width + lu.size.width; val ty = mid.y + mark / 2 + 24.dp.toPx() + (1 - n) * 14.dp.toPx()
            drawText(ze, topLeft = Offset(mid.x - w / 2, ty), alpha = n)
            drawText(lu, topLeft = Offset(mid.x - w / 2 + ze.size.width, ty), alpha = n)
        }
    }
}

// ---- 2. name ---------------------------------------------------------------------------------------------------------

@Composable internal fun FlName(onNext: () -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(Profile.name(context)) }
    val go = { Profile.save(context, name.trim()); Profile.markAsked(context); onNext() }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            FlSkip { Profile.markAsked(context); onNext() }
        }
        Canvas(Modifier.padding(top = 32.dp).size(64.dp)) { zeluTile(center, size.width) }
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.fl_call_you), color = Fl.ink, fontSize = 36.sp, fontWeight = FontWeight.Medium,
            lineHeight = 40.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        BasicTextField(name, { name = it.take(40) }, singleLine = true,
            textStyle = TextStyle(color = Fl.ink, fontSize = 36.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center),
            cursorBrush = SolidColor(Color(0xFFC98E3F)),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (name.isNotBlank()) go() }),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        if (name.isEmpty()) Text(stringResource(R.string.your_name), color = if (Fl.dark) Color(0xFF8E8E93) else Color(0xFF8A8A8A),
                            fontSize = 36.sp, fontWeight = FontWeight.Medium)
                        inner()
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth(if (name.isEmpty()) .1f else 1f).height(1.5.dp).background(Color(0xFFC98E3F)))
                }
            })
        Spacer(Modifier.weight(1f))
        FlButton(stringResource(R.string.continue_label), if (name.isBlank()) 0f else 1f) { go() }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable private fun FlSkip(onClick: () -> Unit) {
    Box(Modifier.heightIn(min = 44.dp).clickable { onClick() }.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.skip_label), color = Fl.soft, fontSize = 15.sp)
    }
}

// ---- 3. month: a gold crown for a date, or the coin on its edge for a working day ------------------------------------

private val WD = listOf(true to 3, true to 2, true to 1, false to 1, false to 2, false to 3)   // fromEnd to n

private fun flPretty(ymd: String): String = java.text.SimpleDateFormat("EEE d MMM", java.util.Locale.getDefault())
    .format(java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).parse(ymd)!!)

private fun wdLabel(i: Int) = listOf("3rd last", "2nd last", "Last", "1st", "2nd", "3rd")[i]

@Composable internal fun FlMonth(onNext: () -> Unit) {
    val context = LocalContext.current
    val start = MonthCycle.rule
    var wd by remember { mutableStateOf(start.payday && !start.fixed) }
    var sat by remember { mutableStateOf(start.sat) }
    val day = remember { Animatable(if (start.payday && start.fixed) start.day.toFloat() else 1f) }
    val wdi = remember { Animatable(if (start.payday && !start.fixed) WD.indexOf(start.fromEnd to start.n).coerceAtLeast(0).toFloat() else 2f) }
    val enter = sceneClock(1300f)
    val swap = remember { Animatable(if (wd) 1f else 0f) }
    LaunchedEffect(wd) { swap.animateTo(if (wd) 1f else 0f, tween(700, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
    val d = day.value.roundToInt().coerceIn(1, 31)
    val w = wdi.value.roundToInt().coerceIn(0, 5)
    fun rule() = if (wd) MonthCycle.Rule(payday = true, fixed = false, fromEnd = WD[w].first, n = WD[w].second, sat = sat)
        else if (d == 1) MonthCycle.Rule() else MonthCycle.Rule(payday = true, fixed = true, day = d)
    val note = remember(wd, d, w, sat) {
        if (wd) {
            val now = java.util.Calendar.getInstance(); val y = now.get(java.util.Calendar.YEAR); val m = now.get(java.util.Calendar.MONTH)
            val today = Dates.today()
            var a = MonthCycle.payday(rule(), y, m); var nm = m
            if (a < today) { nm = m + 1; a = MonthCycle.payday(rule(), y, nm) }
            val b = MonthCycle.payday(rule(), y, nm + 1)
            context.getString(R.string.fl_resets_wd, flPretty(a), flPretty(b))
        } else if (d == 1) context.getString(R.string.fl_resets_first)
        else context.getString(R.string.fl_resets_day, MonthCycle.ord(d), MonthCycle.ord(d - 1))
    }
    val textIn = out(cl((enter - 800f) / 400f))
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.CenterEnd) { FlSkip { onNext() } }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(if (wd) R.string.fl_month_wd else R.string.fl_month_day), color = Fl.ink, fontSize = 34.sp,
            fontWeight = FontWeight.Medium, lineHeight = 38.sp, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp).graphicsLayer { alpha = textIn; translationY = (1 - textIn) * 10.dp.toPx() })
        Box(Modifier.fillMaxWidth().height(if (wd) 260.dp else 170.dp)) {
            if (swap.value < 1f) Crown(day, enter, 1f - swap.value)
            if (swap.value > 0f) EdgeCoin(wdi, swap.value)
        }
        if (wd) Text(stringResource(R.string.fl_working_day), color = Fl.ink, fontSize = 34.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(8.dp))
        Text(note, color = Fl.soft, fontSize = 14.sp, textAlign = TextAlign.Center,
            lineHeight = 20.sp, modifier = Modifier.padding(horizontal = 24.dp).graphicsLayer { alpha = textIn })
        Spacer(Modifier.height(8.dp))
        FlQuiet(stringResource(if (wd) R.string.fl_date_instead else R.string.fl_wd_instead), textIn) { wd = !wd }
        if (wd) FlQuiet(stringResource(if (sat) R.string.fl_sat_on else R.string.fl_sat_off), textIn) { sat = !sat }
        Spacer(Modifier.weight(1f))
        Box(Modifier.padding(horizontal = 24.dp)) { FlButton(stringResource(R.string.continue_label), textIn) { MonthCycle.save(context, rule()); onNext() } }
        Spacer(Modifier.height(24.dp))
    }
}

/** Drag 1:1, rubber-band past the ends, and on release carry the flick into a spring that settles on a whole step. */
private suspend fun settle(f: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>, vStepsPerSec: Float, lo: Float, hi: Float) {
    val target = (f.value + vStepsPerSec * .18f).roundToInt().toFloat().coerceIn(lo, hi)
    f.animateTo(target, spring(dampingRatio = .85f, stiffness = 170f), initialVelocity = vStepsPerSec)
}

private fun rubber(v: Float, lo: Float, hi: Float) = when { v < lo -> lo - (lo - v) * .45f; v > hi -> hi + (v - hi) * .45f; else -> v }

@Composable private fun Crown(day: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>, enter: Float, alpha: Float) {
    val measurer = rememberTextMeasurer()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var last by remember { mutableIntStateOf(day.value.roundToInt()) }
    val step = 13f * PI.toFloat() / 180f
    var raw by remember { mutableStateOf(day.value) }
    Canvas(Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha }.pointerInput(Unit) {
        val vt = VelocityTracker(); val stepPx = size.width * .78f * step
        detectHorizontalDragGestures(onDragStart = { raw = day.value; vt.resetTracking() },
            onDragEnd = { val v = -vt.calculateVelocity().x / stepPx; scope.launch { settle(day, v, 1f, 31f) } }) { ch, dx ->
            vt.addPosition(ch.uptimeMillis, ch.position); raw -= dx / stepPx
            scope.launch { day.snapTo(rubber(raw, 1f, 31f)) }
            val r = day.value.roundToInt().coerceIn(1, 31); if (r != last) { last = r; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
        }
    }) {
        val cx = size.width / 2; val R = size.width * .78f
        val grow = io(cl((enter - 300f) / 700f))
        val bandH = 64.dp.toPx(); val top = 46.dp.toPx(); val faceH = 30.dp.toPx()
        // the coin drops in on its edge, then its rim stretches into the crown
        if (grow < 1f && enter < 1000f) {
            val drop = cl(enter / 300f)
            coin(Offset(cx, lerp(-40f, top + bandH / 2, out(drop))), 34.dp.toPx(), (1 - drop) * 3f * PI.toFloat() + PI.toFloat() / 2 - .4f, upright = false,
                alpha = 1f - grow)
        }
        val half = lerp(34.dp.toPx(), size.width / 2 + 40f, grow)
        clipRect(cx - half, 0f, cx + half, size.height) {
            drawOval(Color(0x331E1408), Offset(cx - R * .7f, top + bandH + 4.dp.toPx()), Size(R * 1.4f, 14.dp.toPx()))
            // top face: black, tilted toward you, with dial marks that turn with the crown
            drawRect(Brush.verticalGradient(listOf(Color(0x00111111), Color(0xFF151515), Color(0xFF2A2A2A)), top - faceH, top), Offset(0f, top - faceH), Size(size.width, faceH))
            // milled band, brightest in the middle where it faces you
            drawRect(Brush.horizontalGradient(listOf(Color(0xFF3A2406), Color(0xFFB07A2E), Color(0xFFFFF1C2), Color(0xFFE3B55E), Color(0xFFB07A2E), Color(0xFF3A2406)),
                cx - R, cx + R), Offset(0f, top), Size(size.width, bandH))
            drawRect(Brush.verticalGradient(listOf(Color(0x55FFFFFF), Color.Transparent, Color(0x66000000)), top, top + bandH), Offset(0f, top), Size(size.width, bandH))
            val p = day.value
            for (i in -120..120) {
                val th = (i / 4f - (p * 4 % 4) / 4f) * step
                if (abs(th) > 1.45f) continue
                val x = cx + R * sin(th); val c = cos(th)
                drawLine(Color(0x66402606), Offset(x, top + 2), Offset(x, top + 9.dp.toPx()), max(1f, 2.2f * c))
                drawLine(Color(0x66402606), Offset(x, top + bandH - 9.dp.toPx()), Offset(x, top + bandH - 2), max(1f, 2.2f * c))
                if (i % 4 == 0) drawLine(Color(0x99F6DA92), Offset(x, top - faceH * .55f), Offset(x, top - 3), max(.8f, 1.6f * c), alpha = c)
            }
            for (n in 1..31) {
                val th = (n - p) * step; if (abs(th) > 1.35f) continue
                val x = cx + R * sin(th); val c = cos(th); val near = cl(1f - abs(n - p))
                val tl = measurer.measure("$n", TextStyle(fontSize = lerp(26f, 34f, near).sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF2A1A04)))
                scale(c, 1f, Offset(x, top + bandH / 2)) {
                    drawText(tl, topLeft = Offset(x - tl.size.width / 2, top + bandH / 2 - tl.size.height / 2), alpha = .35f + .65f * c)
                }
            }
            // the marker: two thin lines either side of the chosen day
            drawLine(Color(0xAA2A1A04), Offset(cx - 26.dp.toPx(), top + 8.dp.toPx()), Offset(cx - 26.dp.toPx(), top + bandH - 8.dp.toPx()), 1.5f)
            drawLine(Color(0xAA2A1A04), Offset(cx + 26.dp.toPx(), top + 8.dp.toPx()), Offset(cx + 26.dp.toPx(), top + bandH - 8.dp.toPx()), 1.5f)
        }
    }
}

@Composable private fun EdgeCoin(wdi: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>, alpha: Float) {
    val measurer = rememberTextMeasurer()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var last by remember { mutableIntStateOf(wdi.value.roundToInt()) }
    var raw by remember { mutableStateOf(wdi.value) }
    val step = 24f * PI.toFloat() / 180f
    val ink = Fl.ink; val soft = Fl.soft
    Canvas(Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha }.pointerInput(Unit) {
        val vt = VelocityTracker(); val stepPx = size.height * .55f * step
        detectVerticalDragGestures(onDragStart = { raw = wdi.value; vt.resetTracking() },
            onDragEnd = { val v = -vt.calculateVelocity().y / stepPx; scope.launch { settle(wdi, v, 0f, 5f) } }) { ch, dy ->
            vt.addPosition(ch.uptimeMillis, ch.position); raw -= dy / stepPx
            scope.launch { wdi.snapTo(rubber(raw, 0f, 5f)) }
            val r = wdi.value.roundToInt().coerceIn(0, 5); if (r != last) { last = r; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
        }
    }) {
        val cy = size.height / 2; val R = size.height * .55f; val thick = 46.dp.toPx()
        val edgeX = 44.dp.toPx()                      // the coin stands on its edge, mostly past the left side
        val slide = out(alpha)
        translate(left = (1 - slide) * -60f) {
            drawRect(Brush.verticalGradient(listOf(Color(0x00000000), Color(0xFF3A2406), Color(0xFFB07A2E), Color(0xFFFFF1C2), Color(0xFFE3B55E),
                Color(0xFFB07A2E), Color(0xFF3A2406), Color(0x00000000)), cy - R, cy + R), Offset(edgeX - thick, cy - R), Size(thick, 2 * R))
            drawRect(Brush.horizontalGradient(listOf(Color(0x55FFFFFF), Color.Transparent, Color(0x66000000)), edgeX - thick, edgeX), Offset(edgeX - thick, cy - R), Size(thick, 2 * R))
            drawRect(Brush.verticalGradient(listOf(Color(0x00151515), Color(0xFF1A1A1A), Color(0x00151515)), cy - R, cy + R), Offset(0f, cy - R), Size(edgeX - thick, 2 * R))
            val p = wdi.value
            for (i in -60..60) {
                val th = (i / 3f - (p * 3 % 3) / 3f) * step; if (abs(th) > 1.45f) continue
                val y = cy + R * sin(th); val c = cos(th)
                drawLine(Color(0x66402606), Offset(edgeX - thick + 2, y), Offset(edgeX - thick + 9.dp.toPx(), y), max(1f, 2.2f * c))
                drawLine(Color(0x66402606), Offset(edgeX - 9.dp.toPx(), y), Offset(edgeX - 2, y), max(1f, 2.2f * c))
            }
            for (n in 0..5) {
                val th = (n - p) * step; if (abs(th) > 1.3f) continue
                val y = cy + R * sin(th); val c = cos(th); val near = cl(1f - abs(n - p))
                val tl = measurer.measure(wdLabel(n), TextStyle(fontSize = lerp(18f, 26f, near).sp, fontWeight = if (near > .5f) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (near > .5f) ink else soft))
                drawText(tl, topLeft = Offset(edgeX + 20.dp.toPx() + (1 - c) * 30f, y - tl.size.height / 2), alpha = c * c)
            }
            drawLine(ink, Offset(edgeX + 6.dp.toPx(), cy), Offset(edgeX + 14.dp.toPx(), cy), 2f)
        }
    }
}

// ---- 4. messages: one coin swings across each bank SMS, which comes back as a clean payment --------------------------

private class FlRow(val from: String, val raw: String, val name: String, val sub: String, val amt: String, val badge: Color, val letter: String)

private val SMS_ROWS = listOf(
    FlRow("HDFC Bank", "Rs.450 spent on card at SWIGGY on 27-12", "Swiggy", "Food · HDFC Bank", "−₹450", Color(0xFFFC8019), "S"),
    FlRow("SBI", "INR 52,000 credited to a/c XX21 by NEFT", "Salary", "Income · SBI", "+₹52,000", Color(0xFF1E9E5A), "S"),
    FlRow("Paytm", "Rs.212 paid to UBER INDIA via UPI", "Uber", "Travel · UPI", "−₹212", Color(0xFF111111), "U"),
)

private fun DrawScope.text(m: TextMeasurer, s: String, x: Float, y: Float, size: Float, color: Color, weight: FontWeight = FontWeight.Normal,
                           right: Boolean = false, alpha: Float = 1f, maxW: Int = Int.MAX_VALUE, center: Boolean = false) {
    val l = m.measure(s, TextStyle(fontSize = size.sp, fontWeight = weight, color = color), maxLines = 1,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, constraints = androidx.compose.ui.unit.Constraints(maxWidth = maxW))
    drawText(l, topLeft = Offset(when { right -> x - l.size.width; center -> x - l.size.width / 2; else -> x }, y - l.size.height / 2), alpha = alpha)
}

@Composable internal fun FlSms(denied: Boolean, smsGiven: Boolean, onAllow: () -> Unit, onSettings: () -> Unit, onNext: () -> Unit,
                               onDemo: () -> Unit, onRestore: () -> Unit) {
    val P = 1700f; val S0 = 300f; val end = S0 + SMS_ROWS.size * P
    val ms = sceneClock(end + 600f)
    val m = rememberTextMeasurer()
    val head = out(cl(ms / 450f)); val tail = out(cl((ms - end) / 400f))
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(48.dp))
        Text(stringResource(R.string.fl_sms_head), color = Fl.ink, fontSize = 30.sp, fontWeight = FontWeight.Medium, lineHeight = 33.sp,
            textAlign = TextAlign.Center, modifier = Modifier.graphicsLayer { alpha = head; translationY = (1 - head) * 12.dp.toPx() })
        Spacer(Modifier.height(16.dp))
        val ink = Fl.ink; val soft = Fl.soft; val bub = Fl.bubble; val inc = Fl.income; val dark = Fl.dark
        Canvas(Modifier.fillMaxWidth().height(250.dp).padding(0.dp)) {
            val w = size.width; val rowH = 66.dp.toPx(); val gap = 80.dp.toPx(); val R = 32.dp.toPx(); val x0 = -24.dp.toPx() - R * .6f
            val y0 = rowH / 2; var drawn = false
            SMS_ROWS.forEachIndexed { i, d ->
                val t = ms - S0 - i * P; if (t < 0) return@forEachIndexed
                val inB = out(cl((t - 250f) / 300f)); val go = cl((t - 450f) / 550f); val back = cl((t - 1000f) / 550f); val k = io(cl((t - 1350f) / 350f))
                var down = 0f; for (j in i + 1 until SMS_ROWS.size) down += io(cl((ms - S0 - j * P) / 350f))
                val y = down * gap
                if (k <= 0f) {
                    val a = inB * (1 - cl((go - .55f) / .3f))
                    translate(top = -(1 - inB) * 16.dp.toPx()) {
                        drawRoundRect(bub, Offset(0f, y), Size(w, rowH), CornerRadius(18.dp.toPx()), alpha = a)
                        text(m, d.from, 16.dp.toPx(), y + 20.dp.toPx(), 12f, soft, FontWeight.Medium, alpha = a)
                        text(m, d.raw, 16.dp.toPx(), y + 44.dp.toPx(), 14f, ink, alpha = a, maxW = (w - 32.dp.toPx()).toInt())
                    }
                    if (go > 0f) clipRect(0f, y, lerp(-60f, w + 60f, io(go)), y + rowH) {
                        drawRoundRect(Color(0x66E9BE6A), Offset(0f, y), Size(w, rowH), CornerRadius(18.dp.toPx()))
                    }
                } else {
                    drawRoundRect(bub, Offset(0f, y), Size(w, rowH), CornerRadius(18.dp.toPx()), alpha = k)
                    text(m, d.name, 56.dp.toPx(), y + 24.dp.toPx(), 16f, ink, FontWeight.SemiBold, alpha = k)
                    text(m, d.sub, 56.dp.toPx(), y + 44.dp.toPx(), 13f, soft, alpha = k)
                    text(m, d.amt, w - 16.dp.toPx(), y + 33.dp.toPx(), 17f, if (d.amt.startsWith("+")) inc else ink, FontWeight.SemiBold, right = true, alpha = k)
                    val sc = lerp(.4f, 1f, k); val bc = Offset(28.dp.toPx(), y + rowH / 2)
                    scale(sc, sc, bc) {
                        drawCircle(if (dark && d.letter == "U") Color(0xFF3A3A3C) else d.badge, 18.dp.toPx(), bc, alpha = k)
                        text(m, d.letter, bc.x, bc.y, 17f, Color.White, FontWeight.Bold, alpha = k, center = true)
                    }
                }
                val trail = { p: Float, from: Float, to: Float, spin: Float, n: Int ->
                    for (g in n downTo 0) { val pg = max(0f, p - g * .03f)
                        coin(Offset(lerp(from, to, pg), y0), R, spin * pg - g * .25f, alpha = if (g == 0) 1f else .12f * (n + 1 - g) / (n + 1)) }
                }
                if (go > 0f && go < 1f) { drawn = true; trail(io(go), x0, w + R + 44.dp.toPx(), 7f * PI.toFloat(), 4) }
                else if (go >= 1f && back < 1f) { drawn = true
                    val p = io(back); for (g in 3 downTo 0) { val pg = max(0f, p - g * .03f)
                        coin(Offset(lerp(w + R + 44.dp.toPx(), x0, pg), y0), R, (1 - pg) * 7f * PI.toFloat(), alpha = if (g == 0) 1f else .12f * (4 - g) / 4) } }
            }
            if (!drawn) coin(Offset(x0, y0), R, 0f, alpha = out(cl(ms / 400f)))
        }
        Spacer(Modifier.weight(1f))
        Text(stringResource(R.string.fl_sms_trust), color = Fl.soft, fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 20.sp,
            modifier = Modifier.graphicsLayer { alpha = tail })
        if (denied) Text(stringResource(R.string.sms_is_needed_to_read), color = ZColor.Warn, fontSize = 13.sp, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(16.dp))
        FlButton(stringResource(when { smsGiven -> R.string.continue_label; denied -> R.string.open_settings; else -> R.string.allow_sms_access }), tail) {
            when { smsGiven -> onNext(); denied -> onSettings(); else -> onAllow() }
        }
        if (!smsGiven) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            FlQuiet(stringResource(R.string.try_sample_data), tail) { onDemo() }
            FlQuiet(stringResource(R.string.restore_from_backup), tail) { onRestore() }
        }
        Spacer(Modifier.height(16.dp))
    }
}

// ---- 5. reminders: a small lock screen; the coin lands on it like a bell and rings once for each nudge ---------------

@Composable internal fun FlNudge(notifGiven: Boolean, onAllow: () -> Unit, onNext: () -> Unit) {
    val P = 1100f; val S0 = 900f
    val rows = listOf(
        Triple(stringResource(R.string.nudge_bill), stringResource(R.string.nudge_bill_sub), stringResource(R.string.nudge_now)),
        Triple(stringResource(R.string.nudge_card), stringResource(R.string.nudge_card_sub), "9:00"),
        Triple(stringResource(R.string.nudge_safe), stringResource(R.string.nudge_safe_sub), "8:30"))
    val end = S0 + rows.size * P
    val ms = sceneClock(end + 600f)
    val m = rememberTextMeasurer()
    val head = out(cl(ms / 450f)); val tail = out(cl((ms - end) / 400f))
    val now = remember { java.util.Date() }
    val clock = remember { java.text.SimpleDateFormat("h:mm", java.util.Locale.getDefault()).format(now) }
    val date = remember { java.text.SimpleDateFormat("EEEE, d MMMM", java.util.Locale.getDefault()).format(now) }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(48.dp))
        Text(stringResource(R.string.nudge_headline), color = Fl.ink, fontSize = 30.sp, fontWeight = FontWeight.Medium, lineHeight = 33.sp,
            textAlign = TextAlign.Center, modifier = Modifier.graphicsLayer { alpha = head; translationY = (1 - head) * 12.dp.toPx() })
        val ink = Fl.ink; val soft = Fl.soft; val card = Fl.card; val dark = Fl.dark
        Canvas(Modifier.fillMaxWidth().height(380.dp)) {
            val w = size.width; val py = 56.dp.toPx(); val ph = 318.dp.toPx()
            val pin = out(cl((ms - 100f) / 450f))
            translate(top = (1 - pin) * 12.dp.toPx()) {
                drawRoundRect(Brush.verticalGradient(if (dark) listOf(Color(0xFF1C1C1E), Color(0xFF111113)) else listOf(Color(0xFFF4F1EC), Color(0xFFECE7DF)), py, py + ph),
                    Offset(0f, py), Size(w, ph), CornerRadius(28.dp.toPx()), alpha = pin)
                text(m, clock, w / 2, py + 62.dp.toPx(), 52f, ink, FontWeight.Light, alpha = pin, center = true)
                text(m, date, w / 2, py + 100.dp.toPx(), 13f, soft, alpha = pin, center = true)
                rows.forEachIndexed { i, (t1, t2, t3) ->
                    val t = ms - S0 - i * P; if (t < 0) return@forEachIndexed
                    val a = out(cl(t / 380f)); var down = 0f
                    for (j in i + 1 until rows.size) down += io(cl((ms - S0 - j * P) / 320f))
                    val y = py + 124.dp.toPx() + down * 62.dp.toPx() - (1 - a) * 24.dp.toPx()
                    drawRoundRect(card, Offset(12.dp.toPx(), y), Size(w - 24.dp.toPx(), 54.dp.toPx()), CornerRadius(16.dp.toPx()), alpha = a)
                    if (!dark) drawRoundRect(Color(0x14281C0A), Offset(12.dp.toPx(), y + 2), Size(w - 24.dp.toPx(), 54.dp.toPx()), CornerRadius(16.dp.toPx()),
                        alpha = a, style = Stroke(1f))
                    zeluTile(Offset(36.dp.toPx(), y + 27.dp.toPx()), 28.dp.toPx(), a)
                    text(m, t1, 60.dp.toPx(), y + 20.dp.toPx(), 14f, ink, FontWeight.SemiBold, alpha = a, maxW = (w - 120.dp.toPx()).toInt())
                    text(m, t2, 60.dp.toPx(), y + 38.dp.toPx(), 12f, soft, alpha = a)
                    text(m, t3, w - 26.dp.toPx(), y + 20.dp.toPx(), 11f, soft, right = true, alpha = a)
                }
            }
            // the coin falls in, bounces on the top edge, then swings like a bell at each nudge
            val r = 22.dp.toPx(); val fall = cl((ms - 350f) / 420f); val land = py - 2
            var cy = lerp(-60f, land, fall * fall)
            if (fall >= 1f) { val b = cl((ms - 770f) / 260f); cy = land - sin(b * PI.toFloat()) * 10.dp.toPx() * (1 - b) }
            var sw = 0f
            rows.indices.forEach { i -> val t = (ms - S0 - i * P) / 1000f; if (t > 0 && t < 1.2f) sw += sin(t * 22f) * exp(-t * 4.5f) * .45f }
            if (ms > 350f) rotate(sw * 180f / PI.toFloat(), Offset(w / 2, cy - r)) { coin(Offset(w / 2, cy), r, 0f) }
        }
        Spacer(Modifier.weight(1f))
        Text(stringResource(R.string.setup_nudge_s), color = Fl.soft, fontSize = 14.sp, textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer { alpha = tail })
        Spacer(Modifier.height(16.dp))
        FlButton(stringResource(if (notifGiven) R.string.continue_label else R.string.setup_nudge_on), tail) { if (notifGiven) onNext() else onAllow() }
        FlQuiet(stringResource(R.string.not_now), tail) { onNext() }
        Spacer(Modifier.height(16.dp))
    }
}

/** The first-launch screens, one after another on a plain page; each fades out as the next rises in. */
@Composable internal fun FirstLaunchFlow(stage: Stage, content: @Composable (Stage) -> Unit) {
    androidx.compose.animation.Crossfade(stage, Modifier.fillMaxSize().background(Fl.page).systemBarsPadding().imePadding(),
        animationSpec = tween(350), label = "firstLaunch") { s -> Box(Modifier.fillMaxSize()) { content(s) } }
}

internal val FIRST_LAUNCH = setOf(Stage.NAME, Stage.MONTH, Stage.PERM, Stage.NOTIF)
