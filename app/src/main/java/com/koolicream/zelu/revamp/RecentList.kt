package com.koolicream.zelu

// Revamp Home: "Recent" section. Today's payments in one card, then "See all payments" and the privacy line.
// Not wired into a page yet.

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One row. [time] is already formatted ("1:05 PM"). [unsorted] = no category yet, shows "What was this?". */
data class RecentPay(val id: Long, val name: String, val category: String, val amount: Double, val time: String, val unsorted: Boolean = false)

private val RecentLock by lazy { PhIcon(phVec("LockT", "M216,96V208a8,8,0,0,1-8,8H48a8,8,0,0,1-8-8V96a8,8,0,0,1,8-8H208A8,8,0,0,1,216,96Z"), phVec("LockL", "M208,80H176V56a48,48,0,0,0-96,0V80H48A16,16,0,0,0,32,96V208a16,16,0,0,0,16,16H208a16,16,0,0,0,16-16V96A16,16,0,0,0,208,80ZM96,56a32,32,0,0,1,64,0V80H96ZM208,208H48V96H208V208Zm-68-56a12,12,0,1,1-12-12A12,12,0,0,1,140,152Z")) }
private val Gold = Color(0xFFC8A04E)

@Composable
fun RecentSection(
    today: List<RecentPay>,
    onPayment: (RecentPay) -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text("Recent", color = ZColor.Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp, top = 32.dp, bottom = 16.dp))
        Column(Modifier.fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x14141414), spotColor = Color(0x14141414))
            .clip(RoundedCornerShape(24.dp)).background(ZColor.Card).padding(horizontal = 16.dp, vertical = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Today", color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (today.isNotEmpty()) Text(money(today.sumOf { it.amount }), color = ZColor.Muted, fontSize = 15.sp)
            }
            if (today.isEmpty()) Text("No payments yet today.", color = ZColor.Muted, fontSize = 14.sp, modifier = Modifier.padding(4.dp, 8.dp))
            today.forEachIndexed { i, p ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(ZColor.Line))
                RecentRow(p) { onPayment(p) }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(ZColor.Line))
            Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onSeeAll).buttonLabel("See all payments"),
                contentAlignment = Alignment.Center) {
                Text("See all payments", color = ZColor.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            DuoIcon(RecentLock, 16.dp, ZColor.Muted)
            Spacer(Modifier.width(8.dp))
            Text("Everything stays on this phone.", color = ZColor.Muted, fontSize = 13.sp)
        }
    }
}

@Composable private fun RecentRow(p: RecentPay, onTap: () -> Unit) {
    val icon = if (p.unsorted) PhMore.Question else PhMore.forCategory(p.category) ?: PhMore.Receipt
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = onTap).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(ZColor.Ink.copy(alpha = 0.06f)), contentAlignment = Alignment.Center) {
            DuoIcon(icon, 22.dp, ZColor.Ink)
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(p.name, color = ZColor.Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (p.unsorted) { Box(Modifier.size(8.dp).clip(CircleShape).background(Gold)); Spacer(Modifier.width(6.dp)) }
                Text((if (p.unsorted) "What was this?" else p.category) + " · " + p.time, color = ZColor.Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(money(p.amount), color = ZColor.Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"))
    }
}

@Composable private fun DuoIcon(ic: PhIcon, size: androidx.compose.ui.unit.Dp, tint: Color) = Box(Modifier.size(size)) {
    Icon(ic.tone, null, Modifier.fillMaxSize(), tint = tint.copy(alpha = 0.2f))
    Icon(ic.line, null, Modifier.fillMaxSize(), tint = tint)
}
