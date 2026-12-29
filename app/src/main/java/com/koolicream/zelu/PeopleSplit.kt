@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.koolicream.zelu

import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.imePadding
import android.content.Context
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Which payments are split with people (the rest of the split ones are split into categories), for the mark on each row. */
object SplitMarks {
    var people by mutableStateOf<Set<String>>(emptySet())
    // The whole payment behind each split, so a split with people still shows as one payment of its full amount.
    var totals by mutableStateOf<Map<String, Long>>(emptyMap())
    fun update(rows: List<Row>) {
        people = rows.filter { it.kind == Kind.LENT && it.id.contains('#') }.map { it.id.substringBefore('#') }.toSet()
        totals = rows.filter { it.id.contains('#') }.groupBy { it.id.substringBefore('#') }.mapValues { (_, rs) -> rs.sumOf { it.paise } }
    }
    /** For lists: a split with people is one row (your share's row, shown with the whole amount); the others' shares stay in People. */
    fun forDisplay(list: List<Row>): List<Row> {
        val shown = list.filter { it.kind == Kind.EXPENSE && it.id.contains('#') && it.id.substringBefore('#') in people }.map { it.id.substringBefore('#') }.toSet()
        return if (shown.isEmpty()) list else list.filterNot { it.kind == Kind.LENT && it.id.contains('#') && it.id.substringBefore('#') in shown }
    }
    /** The whole amount when [r] is your share of a split with people, else null. */
    fun wholeOf(r: Row): Long? = if (r.kind == Kind.EXPENSE && r.id.contains('#') && r.id.substringBefore('#') in people) totals[r.id.substringBefore('#')] else null
}

// Split asks first, in a sheet from the bottom: share it with people, or divide it into categories (the older split).
@Composable internal fun SplitChoiceDialog(s: AppState) {
    val t = s.splitChoice ?: return
    ZSheet(onDismiss = { s.splitChoice = null }) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MerchantTile(t.counterparty ?: t.category, t.category, 40.dp, kind = t.kind)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(stringResource(R.string.split_this_payment), color = ZColor.Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    MutedText(niceName(t.counterparty ?: t.category) + " · " + money(t.amount), 13)
                }
            }
            Spacer(Modifier.height(16.dp))
            @Composable fun option(icon: PhIcon, title: String, sub: String, go: () -> Unit) {
                Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).clip(zRound(16.dp)).zPress().clickable { go() }.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(ZColor.Tile), contentAlignment = Alignment.Center) {
                        DuoIcon(icon, 24.dp, ZColor.Ink)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, color = ZColor.Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(sub, color = ZColor.Muted, fontSize = 13.sp, lineHeight = 18.sp)
                    }
                    DuoIcon(DIc.CaretRight, 16.dp, ZColor.Muted)
                }
            }
            Column(Modifier.fillMaxWidth().rvCard().padding(vertical = 4.dp)) {
                option(DIc.UsersThree, stringResource(R.string.split_with_people), stringResource(R.string.split_with_people_sub)) { s.splitChoice = null; s.peopleSplitFor = t }
                RvDivider()
                option(DIc.ArrowsSplit, stringResource(R.string.split_into_categories), stringResource(R.string.split_into_categories_sub)) { s.splitChoice = null; s.splitFor = t }
            }
            Spacer(Modifier.height(8.dp))
            QuietButton(stringResource(R.string.cancel), Modifier.align(Alignment.CenterHorizontally)) { s.splitChoice = null }
        }
    }
}

