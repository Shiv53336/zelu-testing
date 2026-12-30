package com.koolicream.zelu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// The mock's line icons, drawn on its 24-unit grid from the same path data.

internal object LineIcons {
    const val MENU = "M4 7h16M4 12h16M4 17h16"
    const val LEFT = "M15 5l-7 7 7 7"
    const val RIGHT = "M9 5l7 7-7 7"
    const val DOWN = "M6 9l6 6 6-6"
    const val PLUS = "M12 5v14M5 12h14"
    const val CLOSE = "M6 6l12 12M18 6L6 18"
    const val CHECK = "M5 12.5l4.5 4.5L19 7"
    const val MONEY_IN = "M17 7L7 17M7 9v8h8"
    const val CALENDAR = "M4 6h16v14H4zM4 10h16M8 3v5M16 3v5"
    const val TREND = "M3 17l6-6 4 4 8-8M15 7h6v6"
    const val STEADY = "M3 15l6-4 4 3 8-6"
    const val TAG = "M4 4h7l9 9-7 7-9-9zM8 8h.01"
    const val SMS = "M4 5h16v11H9l-5 4z"
    const val FILE = "M6 3h8l4 4v14H6zM14 3v4h4"
    const val LIST = "M8 6h12M8 12h12M8 18h12M4 6h.01M4 12h.01M4 18h.01"
    internal const val LID = "M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z"
    internal const val PUPIL = "M12 9a3 3 0 1 1 0 6 3 3 0 0 1 0-6z"
    internal const val SLASH = "M4 4l16 16"
    internal const val CRESCENT = "M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z"
    internal const val RAYS = "M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"

    private val made = HashMap<String, Path>()
    fun path(d: String): Path = made.getOrPut(d) { PathParser().parsePathString(d).toPath() }
}

private fun line(w: Float) = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)

/** Draws in the mock's 24 by 24 units whatever the icon's size. */
private fun DrawScope.on24(block: DrawScope.() -> Unit) = scale(size.minDimension / 24f, Offset.Zero) { block() }

@Composable internal fun LineIcon(icon: String, tint: Color, modifier: Modifier = Modifier, size: Dp = 24.dp, stroke: Float = 1.75f) {
    Canvas(modifier.size(size)) { on24 { drawPath(LineIcons.path(icon), tint, style = line(stroke)) } }
}

/** The eye: hiding amounts narrows the lid, shrinks the pupil away and draws a slash across. */
@Composable internal fun EyeIcon(hidden: Boolean, tint: Color) {
    val k by animateFloatAsState(if (hidden) 1f else 0f, tween(300, easing = Look.easeOut), label = "eye")
    val slash = remember { PathMeasure().apply { setPath(LineIcons.path(LineIcons.SLASH), false) } }
    Canvas(Modifier.size(24.dp)) {
        on24 {
            val c = Offset(12f, 12f)
            scale(1f, 1f - 0.5f * k, c) { drawPath(LineIcons.path(LineIcons.LID), tint, style = line(1.75f)) }
            if (k < 1f) scale(1f - 0.6f * k, c) { drawPath(LineIcons.path(LineIcons.PUPIL), tint, alpha = 1f - k, style = line(1.75f)) }
            if (k > 0f) drawPath(Path().also { slash.getSegment(0f, slash.length * k, it, true) }, tint, style = line(1.75f))
        }
    }
}

@Composable internal fun MoonIcon(on: Boolean, tint: Color) {
    val k by animateFloatAsState(if (on) 1f else 0f, tween(360, easing = Look.easeOut), label = "moon")
    Canvas(Modifier.size(20.dp)) {
        on24 { rotate(-35f * (1 - k), Offset(12f, 12f)) { scale(0.86f + 0.14f * k, Offset(12f, 12f)) { drawPath(LineIcons.path(LineIcons.CRESCENT), tint, style = line(1.9f)) } } }
    }
}

@Composable internal fun SunIcon(on: Boolean, tint: Color) {
    val k by animateFloatAsState(if (on) 1f else 0f, tween(360, easing = Look.easeOut), label = "sun")
    Canvas(Modifier.size(20.dp)) {
        on24 {
            drawCircle(tint, 4f, Offset(12f, 12f), style = line(1.9f))
            rotate(-45f * (1 - k), Offset(12f, 12f)) { scale(0.6f + 0.4f * k, Offset(12f, 12f)) { drawPath(LineIcons.path(LineIcons.RAYS), tint, alpha = 0.4f + 0.6f * k, style = line(1.9f)) } }
        }
    }
}

private object TabIcons {
    val off = mapOf(
        Tab.LEDGER to "M4 11l8-7 8 7v8a1 1 0 0 1-1 1h-4v-6h-6v6H5a1 1 0 0 1-1-1z",
        Tab.PAYEES to "M6 3h12v18l-3-2-3 2-3-2-3 2zM9 8h6M9 12h6",
        Tab.SPEND to "M12 3a9 9 0 1 0 9 9h-9zM15 3.5A9 9 0 0 1 20.5 9H15z",
        Tab.DUES to "M4 6h16v14H4zM4 10h16M8 3v5M16 3v5")
    const val WALLS = "M5 11.2h14V19a1 1 0 0 1-1 1h-4v-5.5h-4V20H6a1 1 0 0 1-1-1z"
    const val ROOF = "M3 11.5L12 4l9 7.5"
    const val RECEIPT = "M5.5 2.5h13v19l-3.25-2.2L12 21.5l-3.25-2.2L5.5 21.5z"
    const val PIE = "M11 4a9 9 0 1 0 9 9h-9z"
    const val SLICE = "M14 1.5a8.5 8.5 0 0 1 8.5 8.5H14z"
    const val RINGS = "M8 3v4M16 3v4"
    const val HEAD = "M4 7a1 1 0 0 1 1-1h14a1 1 0 0 1 1 1v3H4z"
    const val PAGE = "M4 11h16v8a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1z"
    const val TICK = "M9 15.5l2 2 4-4"
}

/** A tab's icon: an outline, or, on the open tab, solid parts that act out what the tab is once (380 ms). */
@Composable internal fun TabIcon(tab: Tab, on: Boolean, tint: Color, cut: Color) {
    val still = noMotion()
    val clock = remember { Animatable(1f) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(on) {
        if (on && !still && !first[0]) { clock.snapTo(0f); clock.animateTo(1f, tween(380, easing = LinearEasing)) }
        first[0] = false
    }
    val tick = remember { PathMeasure().apply { setPath(LineIcons.path(TabIcons.TICK), false) } }
    Canvas(Modifier.size(24.dp)) {
        val t = clock.value
        val e = Look.easeOut.transform(t)
        fun late(from: Float) = Look.easeOut.transform(((t - from) / (1f - from)).coerceIn(0f, 1f))
        fun p(d: String) = LineIcons.path(d)
        on24 {
            if (!on) { drawPath(p(TabIcons.off.getValue(tab)), tint, style = line(1.75f)); return@on24 }
            when (tab) {
                Tab.LEDGER -> {   // the walls rise, then the roof settles on them
                    scale(1f, 0.62f + 0.38f * e, Offset(12f, 20f)) { drawPath(p(TabIcons.WALLS), tint) }
                    val r = late(0.3f)
                    translate(0f, -5f * (1 - r)) { drawPath(p(TabIcons.ROOF), tint, alpha = r, style = line(2f)) }
                }
                Tab.PAYEES -> {   // the receipt prints, then its lines write in
                    clipRect(0f, 0f, 24f, 24f * e) { drawPath(p(TabIcons.RECEIPT), tint) }
                    val w = 6f * late(0.4f)
                    if (w > 0f) for (y in listOf(8f, 12f)) drawLine(cut, Offset(9f, y), Offset(9f + w, y), 1.8f, StrokeCap.Round)
                }
                Tab.SPEND -> {    // the slice swings into the pie
                    scale(0.9f + 0.1f * e, Offset(11f, 13f)) { drawPath(p(TabIcons.PIE), tint) }
                    rotate(-80f * (1 - e), Offset(14f, 10f)) { drawPath(p(TabIcons.SLICE), tint, alpha = 0.3f + 0.7f * e) }
                }
                else -> {         // the page flips down, then the tick draws
                    translate(0f, -3f * (1 - e)) { drawPath(p(TabIcons.RINGS), tint, style = line(2f)) }
                    drawPath(p(TabIcons.HEAD), tint)
                    scale(1f, 0.3f + 0.7f * e, Offset(12f, 11f)) { drawPath(p(TabIcons.PAGE), tint, alpha = 0.3f + 0.7f * e) }
                    val k = late(0.45f)
                    if (k > 0f) drawPath(Path().also { tick.getSegment(0f, tick.length * k, it, true) }, cut, style = line(1.8f))
                }
            }
        }
    }
}
