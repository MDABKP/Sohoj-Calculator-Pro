package com.mycalc.app

import androidx.compose.foundation.border
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

private val ITEM: Color get() = Theme.p.entry
private val SOFT: Color get() = Theme.p.key
private val DIMC: Color get() = Theme.p.dim
private val ACCC: Color get() = Theme.acc
private val RED = Color(0xFFE8432E)
private val MONTHS = listOf(
    "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
    "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
)

private fun cal(t: Long) = Calendar.getInstance().apply { timeInMillis = t }
private fun dayKey(c: Calendar) = c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR)

private fun dayLabel(t: Long): String {
    val c = cal(t)
    val now = Calendar.getInstance()
    if (dayKey(c) == dayKey(now)) return "আজ"
    now.add(Calendar.DAY_OF_YEAR, -1)
    if (dayKey(c) == dayKey(now)) return "গতকাল"
    return "${c.get(Calendar.DAY_OF_MONTH)} ${Lang.ui(MONTHS[c.get(Calendar.MONTH)])} ${c.get(Calendar.YEAR)}"
}

private fun clock(t: Long): String {
    val c = cal(t)
    val h = c.get(Calendar.HOUR_OF_DAY)
    val part = when {
        h < 4 -> "রাত"
        h < 6 -> "ভোর"
        h < 12 -> "সকাল"
        h < 15 -> "দুপুর"
        h < 18 -> "বিকাল"
        h < 20 -> "সন্ধ্যা"
        else -> "রাত"
    }
    val h12 = if (h % 12 == 0) 12 else h % 12
    return "${Lang.ui(part)} $h12:" + c.get(Calendar.MINUTE).toString().padStart(2, '0')
}

class HistActions(
    val close: () -> Unit,
    val use: (HistItem) -> Unit,
    val delete: (List<HistItem>) -> Unit,
    val askDelete: () -> Unit,
    val copy: (String) -> Unit
)

/** selected == null মানে সাধারণ অবস্থা, নাহলে বাছাই চলছে */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryList(
    items: List<HistItem>,
    selected: Set<HistItem>?,
    onSelect: (Set<HistItem>?) -> Unit,
    actions: HistActions,
    modifier: Modifier
) {
    if (items.isEmpty()) {
        Column(modifier.fillMaxWidth(), Arrangement.Center, Alignment.CenterHorizontally) {
            Clock(Modifier.size(44.dp).clickable { actions.close() }, DIMC.copy(alpha = .5f))
            Spacer(Modifier.height(10.dp))
            Text("এখনো কোনো হিসাব নেই", color = DIMC, textAlign = TextAlign.Center)
            Text("= চাপলে হিসাব এখানে জমা হবে", color = DIMC.copy(alpha = .7f), fontSize = 12.sp)
        }
        return
    }
    val state = rememberLazyListState()
    var swiped by remember { mutableStateOf<HistItem?>(null) }
    val groups = items.groupBy { dayKey(cal(it.t)) }.values.toList()
    // নতুন হিসাব নিচে থাকে, তাই খুললে নিচে দেখায়
    LaunchedEffect(Unit) { state.scrollToItem(items.size + groups.size) }

    Column(modifier.fillMaxWidth()) {
        Header(items, selected, onSelect, actions)
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state, verticalArrangement = Arrangement.Bottom) {
            groups.forEach { group ->
                stickyHeader {
                    Row(
                        Modifier.fillMaxWidth().background(PANELC)
                            .clickable(enabled = selected != null) {
                                val s = selected ?: emptySet()
                                onSelect(if (s.containsAll(group)) s - group.toSet() else s + group)
                            }
                            .padding(top = 8.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(dayLabel(group[0].t), Modifier.weight(1f), color = Theme.p.txt, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        if (selected != null) Tick(selected.containsAll(group))
                    }
                }
                this.items(group.size) { i ->
                    val item = group[i]
                    Entry(item, selected, onSelect, swiped == item, { swiped = it }, actions)
                }
            }
        }
    }
}

private val PANELC: Color get() = Theme.p.panel

@Composable
private fun Header(
    items: List<HistItem>,
    selected: Set<HistItem>?,
    onSelect: (Set<HistItem>?) -> Unit,
    actions: HistActions
) {
    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(ACCC)
                .clickable { if (selected != null) onSelect(null) else actions.close() },
            Alignment.Center
        ) { Clock(Modifier.size(16.dp), Theme.p.txt) }
        Spacer(Modifier.width(8.dp))
        if (selected == null) {
            Text("আগের হিসাব", color = Theme.p.txt, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("${items.size} টি", Modifier.padding(start = 8.dp).weight(1f), color = DIMC, fontSize = 13.sp)
        } else {
            Text("${selected.size} টি নির্বাচিত", Modifier.weight(1f), color = Theme.p.txt, fontSize = 14.sp, maxLines = 1)
            Small(if (selected.size == items.size) "বাদ" else "সব") {
                onSelect(if (selected.size == items.size) emptySet() else items.toSet())
            }
            Spacer(Modifier.width(6.dp))
            Small("বাতিল") { onSelect(null) }
            Spacer(Modifier.width(6.dp))
        }
        Box(
            Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(SOFT)
                .clickable {
                    if (selected == null) onSelect(emptySet())
                    else if (selected.isNotEmpty()) actions.askDelete()
                },
            Alignment.Center
        ) {
            Icon(Icons.Default.Delete, "মুছুন", Modifier.size(17.dp), tint = Color(0xFFFF6B5E))
        }
    }
}

@Composable
private fun Small(label: String, onClick: () -> Unit) {
    Text(
        label,
        Modifier.clip(RoundedCornerShape(9.dp)).background(SOFT).clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        color = Theme.p.txt, fontSize = 13.sp
    )
}

@Composable
private fun Tick(on: Boolean) {
    Box(
        Modifier.size(20.dp).clip(RoundedCornerShape(6.dp))
            .background(if (on) ACCC else Color.Transparent)
            .border(2.dp, if (on) ACCC else DIMC, RoundedCornerShape(6.dp)),
        Alignment.Center
    ) { if (on) Icon(Icons.Default.Check, null, Modifier.size(14.dp), tint = Color.White) }
}

@Composable
private fun Clock(modifier: Modifier, color: Color) {
    Canvas(modifier) {
        val w = size.minDimension
        drawCircle(color, w * .42f, style = androidx.compose.ui.graphics.drawscope.Stroke(w * .1f))
        drawLine(color, center, Offset(center.x, center.y - w * .24f), w * .1f)
        drawLine(color, center, Offset(center.x + w * .18f, center.y + w * .1f), w * .1f)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Entry(
    item: HistItem,
    selected: Set<HistItem>?,
    onSelect: (Set<HistItem>?) -> Unit,
    isSwiped: Boolean,
    setSwiped: (HistItem?) -> Unit,
    actions: HistActions
) {
    val reveal = with(LocalDensity.current) { 76.dp.toPx() }
    var drag by remember(item) { mutableStateOf<Float?>(null) }
    var menu by remember(item) { mutableStateOf(false) }
    val rest = if (isSwiped && selected == null) -reveal else 0f
    val animated by animateFloatAsState(drag ?: rest, label = "swipe")
    val x = drag ?: animated
    val on = selected?.contains(item) == true
    val shape = RoundedCornerShape(14.dp)

    Box(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        if (x < -1f) {
            Box(
                Modifier.matchParentSize().clip(shape).background(RED)
                    .clickable { setSwiped(null); actions.delete(listOf(item)) }
                    .padding(end = 26.dp),
                Alignment.CenterEnd
            ) { Icon(Icons.Default.Delete, "মুছুন", tint = Color.White) }
        }
        Row(
            Modifier.fillMaxWidth()
                .graphicsLayer { translationX = x }
                .clip(shape)
                .background(ITEM)
                .border(2.dp, if (on) ACCC else Color.Transparent, shape)
                .pointerInput(item, selected == null, isSwiped) {
                    if (selected != null) return@pointerInput
                    var pos = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { pos = if (isSwiped) -reveal else 0f; drag = pos },
                        onDragEnd = { setSwiped(if (pos < -reveal * .4f) item else null); drag = null },
                        onDragCancel = { drag = null }
                    ) { change, amount ->
                        change.consume()
                        pos = (pos + amount).coerceIn(-reveal * 1.3f, 0f)
                        drag = pos
                    }
                }
                .combinedClickable(
                    onClick = {
                        if (selected != null) onSelect(if (on) selected - item else selected + item)
                        else if (isSwiped) setSwiped(null)
                        else actions.use(item)
                    },
                    onLongClick = { if (selected == null) menu = true }
                )
                .padding(start = 14.dp, end = 14.dp, top = 7.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selected != null) {
                Tick(on)
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Row(Modifier.fillMaxWidth()) {
                    Text(clock(item.t), color = Theme.p.txt, fontSize = 13.sp)
                    // কোন মোডের হিসাব
                    val shopItem = HistMode.isShop(item.t)
                    Text(
                        if (shopItem) "দোকান" else "সাধারণ", color = if (shopItem) Theme.acc else Theme.p.dim, fontSize = 10.sp,
                        modifier = Modifier.padding(start = 6.dp)
                            .border(1.dp, (if (shopItem) Theme.acc else Theme.p.dim).copy(alpha = .5f), RoundedCornerShape(50))
                            .padding(horizontal = 6.dp)
                    )
                    Text(
                        fmtExpr(item.e), Modifier.weight(1f).padding(start = 10.dp),
                        color = Theme.p.txt, fontSize = 16.sp,
                        fontWeight = FontWeight.Medium, textAlign = TextAlign.End
                    )
                }
                if (item.x.isNotEmpty()) Text("= " + item.x, color = ACCC, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
                Text("= " + fmtVal(item.value) + if (item.u.isEmpty()) "" else " " + item.u, color = ACCC, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                if (item.n.isNotEmpty()) {
                    Text("নোট: " + fmtExpr(item.n) + " = " + fmtVal(item.value), color = DIMC, fontSize = 13.sp, textAlign = TextAlign.End)
                }
            }
            DropdownMenu(menu, { menu = false }, Modifier.background(Theme.p.key)) {
                DropdownMenuItem(text = { Text("ফলাফল কপি", color = Theme.p.txt) }, onClick = {
                    menu = false; actions.copy(item.r.replaceFirst("−", "-"))
                })
                DropdownMenuItem(text = { Text("হিসাবসহ কপি", color = Theme.p.txt) }, onClick = {
                    menu = false; actions.copy(Lang.ui(fmtExpr(item.e) + " = " + (if (item.x.isEmpty()) "" else item.x + " = ") + fmtVal(item.value) + (if (item.u.isEmpty()) "" else " " + item.u)))
                })
                DropdownMenuItem(text = { Text("মুছুন", color = Theme.p.txt) }, onClick = {
                    menu = false; actions.delete(listOf(item))
                })
            }
        }
    }
}
