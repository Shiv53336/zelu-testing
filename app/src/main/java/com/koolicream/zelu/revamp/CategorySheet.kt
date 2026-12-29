@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.koolicream.zelu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Pick a category, from the revamp mock: a sheet with a title and close button, a search box, then a grid of
 * icon tiles four to a row under small headings. The picked one has a black ring. [footer] sits under the grid.
 */
@Composable internal fun CategoryGridSheet(title: String, sections: List<Pair<String, List<Pick>>>, onDismiss: () -> Unit,
                                           footer: (@Composable () -> Unit)? = null) {
    var q by remember { mutableStateOf("") }
    val f = q.trim().lowercase()
    ZSheet(onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = ZColor.Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                RvCircle(DIc.X, stringResource(R.string.cancel), onDismiss)
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp)).background(ZColor.Tile).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(androidx.compose.material.icons.Icons.Rounded.Search, null, tint = ZColor.Muted, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = ZColor.Ink, fontSize = 15.sp),
                    cursorBrush = SolidColor(ZColor.Ink), modifier = Modifier.weight(1f),
                    decorationBox = { inner -> if (q.isEmpty()) Text(stringResource(R.string.pick_search), color = ZColor.Muted, fontSize = 15.sp); inner() })
            }
            Column(Modifier.fillMaxWidth().heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                var any = false
                sections.forEach { (head, items) ->
                    val shown = items.filter { f.isEmpty() || it.label.lowercase().contains(f) }
                    if (shown.isEmpty()) return@forEach
                    any = true
                    Text(head, color = ZColor.Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp))
                    shown.chunked(4).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { p -> CatTile(p, Modifier.weight(1f)) }
                            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                if (!any) Text(stringResource(R.string.pick_nothing), color = ZColor.Muted, fontSize = 14.sp, modifier = Modifier.padding(16.dp))
            }
            footer?.let { Spacer(Modifier.height(8.dp)); it() }
        }
    }
}

@Composable private fun CatTile(p: Pick, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).clickable { p.onClick() }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(ZColor.Tile)
            .then(if (p.selected) Modifier.border(2.dp, ZColor.Ink, RoundedCornerShape(16.dp)) else Modifier), contentAlignment = Alignment.Center) {
            val ph = PhMore.forCategory(p.label)
            if (ph != null) DuoIcon(ph, 24.dp, p.tint) else Icon(p.icon, null, tint = p.tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(p.label, color = if (p.selected) ZColor.Ink else ZColor.Muted, fontSize = 12.sp, fontWeight = if (p.selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}
