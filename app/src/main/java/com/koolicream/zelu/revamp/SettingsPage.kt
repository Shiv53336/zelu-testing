package com.koolicream.zelu

// Settings, as in the design: a back button, your name with when your month starts, then one white card of plain rows.
// Each row opens the screen that already does that job. "More settings" keeps the old menu's other parts within reach
// (alerts, help, reading messages again and the rest), so nothing is lost.

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable internal fun SettingsPage(s: AppState) {
    val ctx = LocalContext.current
    fun close() { s.settingsOpen = false }
    fun go(f: () -> Unit) { close(); f() }
    val rows: List<Triple<PhIcon, String, () -> Unit>> = listOf(
        Triple(PhMore.Wallet, "Accounts and cards") { go { s.stage = Stage.ACCOUNTS } },
        Triple(Ph.CalendarCheck, "Month starts on") { go { s.monthCycleOpen = true } },
        Triple(Ph.ChartDonut, "Budget and limits") { go { s.budgetsOpen = true } },
        Triple(PhMore.ShoppingBag, "Categories") { go { s.catsOpen = true } },
        Triple(PadIc.Gear, "Theme") { go { s.themeOpen = true } },
        Triple(DIc.ChatText, "Read SMS") { go { s.menuSection = "Bank messages"; s.menuOpen = true } },
        Triple(PhMore.Receipt, "Backup and export") { go { s.menuSection = "Backup and privacy"; s.menuOpen = true } },
        Triple(PhMore.ShieldCheck, "Privacy") { go { s.privacyOpen = true } },
    )
    Dialog({ close() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        PageWindow()
        Column(Modifier.fillMaxSize().background(ZColor.Paper).statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
            // The design's page top: a 40 back button (48 to touch) and the title at 20.
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.offset(x = (-4).dp)) { RvCircle(DIc.CaretLeft, "Back") { close() } }
                Text("Settings", color = ZColor.Ink, fontSize = 20.sp, letterSpacing = (-0.4).sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 2.dp))
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                val name = Profile.name(ctx)
                Row(Modifier.fillMaxWidth().setCard().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(ZColor.Tile), contentAlignment = Alignment.Center) {
                        DuoIcon(DIc.User, 20.dp, ZColor.Ink, 0.3f)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name.ifBlank { "You" }, color = ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(MonthCycle.describe(), color = ZColor.Muted, fontSize = 12.sp, maxLines = 2)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Column(Modifier.fillMaxWidth().setCard().padding(vertical = 14.dp)) {
                    rows.forEachIndexed { i, (ic, label, act) ->
                        if (i > 0) HorizontalDivider(color = ZColor.Line, thickness = 1.dp, modifier = Modifier.padding(horizontal = 14.dp))
                        SetRow(ic, label, onClick = act)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Column(Modifier.fillMaxWidth().setCard()) {
                    SetRow(PhMore.Wrench, "More settings", dot = s.missedCount > s.missedSeen) { go { s.menuSection = null; s.menuOpen = true } }
                }
                Text("Everything stays on this phone.", color = ZColor.Muted, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

/** The design's plain card: 20 corners and a soft shadow on light pages. */
private fun Modifier.setCard(): Modifier = (if (ZTheme.dark) this else softShadow(RoundedCornerShape(20.dp), Triple(1f, 2f, 0.06f), Triple(4f, 12f, 0.05f), ink = androidx.compose.ui.graphics.Color(0xFF141414)))
    .clip(RoundedCornerShape(20.dp)).background(ZColor.Card)

@Composable private fun SetRow(ic: PhIcon, label: String, dot: Boolean = false, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(ZColor.Tile), contentAlignment = Alignment.Center) { DuoIcon(ic, 20.dp, ZColor.Ink, 0.3f) }
        Spacer(Modifier.width(12.dp))
        Text(label, color = ZColor.Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        if (dot) Box(Modifier.padding(end = 8.dp).size(8.dp).clip(CircleShape).background(ZColor.Warn))
        DuoIcon(PhMore.CaretRight, 16.dp, ZColor.Ink, 0.3f)
    }
