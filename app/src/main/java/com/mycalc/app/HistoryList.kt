package com.mycalc.app

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.nativeCanvas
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Density
import java.util.Calendar

private val ITEM: Color get() = Theme.p.entry
private val SOFT: Color get() = Theme.p.key
private val DIMC: Color get() = Theme.p.dim
private val ACCC: Color get() = Theme.acc
private val RED = Color(0xFFE8432E)
// পুরোনো অ্যাপের মতো: হালকা থিমে ইতিহাসের লেখা একটু গাঢ় (৭০% লেখার রং + ৩০% কালো)
private val HTXT: Color get() = Theme.p.txt.let {
    if (Theme.p.id in listOf("light", "cream", "cpastel", "cmixl", "cfulll")) Color(it.red * .7f, it.green * .7f, it.blue * .7f) else it
}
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
    val time = "$h12:" + c.get(Calendar.MINUTE).toString().padStart(2, '0')
    // ইংরেজিতে AM/PM, বাংলায় আগে সকাল/বিকাল (পুরোনো অ্যাপের bnClock)
    return if (Lang.en) "$time " + (if (h < 12) "AM" else "PM") else "${Lang.ui(part)} $time"
}

/** পুরোনো অ্যাপের WebView-এর মতো: লেখা ফোনের ফন্ট সাইজ অনুযায়ী বড়-ছোট হয় */
@Composable
internal fun SystemFont(content: @Composable () -> Unit) {
    val scale = LocalContext.current.resources.configuration.fontScale
    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale), content = content)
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
    leaving: List<HistItem>,
    modifier: Modifier,
    anim: Modifier
) {
    // পুরোনো অ্যাপের মতো: তালিকা দুই পাশে ৬dp চওড়া ও ৬dp উপরে
    val wide = modifier.layout { m, c ->
        val x = 6.dp.roundToPx()
        val p = m.measure(c.copy(minWidth = c.maxWidth + 2 * x, maxWidth = c.maxWidth + 2 * x, minHeight = c.maxHeight + x, maxHeight = c.maxHeight + x))
        layout(c.maxWidth, c.maxHeight) { p.place(-x, -x) }
    }
        // ফেডের লেয়ার চওড়া করার পরে বসে, নাহলে অ্যানিমেশনের সময় দুই পাশ কেটে যায়
        .then(anim)
    if (items.isEmpty()) {
        Column(wide.fillMaxWidth(), Arrangement.Top, Alignment.CenterHorizontally) {
            Spacer(Modifier.height(40.dp))
            LineIcon(CLOCK, DIMC.copy(alpha = .5f), Modifier.size(44.dp).clickable { actions.close() })
            Spacer(Modifier.height(10.dp))
            Text("এখনো কোনো হিসাব নেই", color = DIMC, fontSize = 16.sp, textAlign = TextAlign.Center)
            Text("= চাপলে হিসাব এখানে জমা হবে", Modifier.padding(top = 4.dp), color = DIMC.copy(alpha = .7f), fontSize = 12.sp)
        }
        return
    }
    val state = rememberLazyListState()
    var swiped by remember { mutableStateOf<HistItem?>(null) }
    val groups = items.groupBy { dayKey(cal(it.t)) }.values.toList()
    // নতুন হিসাব নিচে থাকে, তাই খুললে নিচে দেখায়
    LaunchedEffect(Unit) { state.scrollToItem(items.size + groups.size) }
    // দিনের শিরোনাম উপরে চলে গেলে হেডারের নিচে সেই তারিখ দেখায়
    val labelBottom = with(LocalDensity.current) { 8.dp.toPx() }
    val current by remember(items) {
        derivedStateOf {
            var start = 0
            var found: List<HistItem>? = null
            for (g in groups) {
                val at = state.firstVisibleItemIndex - start
                if (at in 0..g.size) {
                    val height = state.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 0
                    if (at > 0 || state.firstVisibleItemScrollOffset >= height - labelBottom) found = g
                    break
                }
                start += g.size + 1
            }
            found
        }
    }

    // বাম মেনুর মতো: খোলার পর নিচ থেকে ওপরে একটার পর একটা ফুটে ওঠে
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        withFrameNanos { }
        val total = Cfg.ms(APPEAR_END)
        appear.animateTo(total.toFloat(), tween(total, easing = LinearEasing))
    }
    fun row(index: Int) = Modifier.graphicsLayer {
        val last = state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: index
        val n = (last - index).coerceIn(0, 8)
        val t = ((appear.value - Cfg.ms(100 + n * 34)) / Cfg.ms(300)).coerceIn(0f, 1f)
        val v = 1f - (1f - t) * (1f - t)
        alpha = v
        translationX = -18.dp.toPx() * (1f - v)
    }

    Column(wide.fillMaxWidth()) {
        Header(items, selected, onSelect, actions)
        DateChip(current, selected, onSelect)
        Spacer(Modifier.height(6.dp))
        // উপর-নিচের কিনারায় কার্ড ধারালোভাবে না কেটে ঝাপসা হয়ে মিলায়
        val fadeBottom = Modifier
            .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                // উপরে আরও কার্ড লুকানো থাকলে তবেই উপরটা ঝাপসা
                if (state.canScrollBackward) drawRect(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color.Black), startY = 0f, endY = 8.dp.toPx()
                    ),
                    blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
                )
                drawRect(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(androidx.compose.ui.graphics.Color.Black, androidx.compose.ui.graphics.Color.Transparent),
                        startY = size.height - 8.dp.toPx(), endY = size.height
                    ),
                    blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
                )
            }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().then(fadeBottom), state, contentPadding = PaddingValues(bottom = 14.dp)) {
            var at = 0
            groups.forEach { group ->
                val head = at
                at += group.size + 1
                item {
                    Row(
                        row(head).fillMaxWidth()
                            .clickable(enabled = selected != null) { toggleGroup(group, selected, onSelect) }
                            .padding(start = 2.dp, end = 2.dp, top = 10.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(dayLabel(group[0].t), color = HTXT, fontSize = 13.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
                        if (selected != null) GroupTick(group, selected, 20)
                    }
                }
                this.items(group.size) { i ->
                    val item = group[i]
                    Box(row(head + 1 + i)) {
                        Entry(item, selected, onSelect, swiped == item, { swiped = it }, leaving.indexOf(item), leaving.size, actions)
                    }
                }
            }
        }
    }
}

private const val APPEAR_END = 100 + 8 * 34 + 300
private const val TRASH = "M4 7h16M10 11v6M14 11v6M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12M9 7V4h6v3"
private const val BACK_CLOCK = "M12 8l0 4l2 2 M3.05 11a9 9 0 1 1 .5 4m-.5 5v-5h5"
private const val CLOCK = "M2 12a10 10 0 1 0 20 0a10 10 0 1 0-20 0 M12 6v6l4 2"

private fun toggleGroup(group: List<HistItem>, selected: Set<HistItem>?, onSelect: (Set<HistItem>?) -> Unit) {
    val s = selected ?: return
    onSelect(if (s.containsAll(group)) s - group.toSet() else s + group)
}

@Composable
private fun DateChip(group: List<HistItem>?, selected: Set<HistItem>?, onSelect: (Set<HistItem>?) -> Unit) {
    Row(
        Modifier.padding(start = 2.dp, top = 2.dp).fillMaxWidth().height(22.dp)
            .clickable(enabled = selected != null && group != null) { toggleGroup(group!!, selected, onSelect) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (group != null) {
            val fade = remember { Animatable(0f) }
            LaunchedEffect(Unit) { fade.animateTo(1f, tween(Cfg.ms(200))) }
            Text(dayLabel(group[0].t), Modifier.graphicsLayer { alpha = fade.value }, color = HTXT, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            if (selected != null) GroupTick(group, selected, 16)
        }
    }
}

/** দিনের সব বাছাই হলে টিক, কিছু হলে দাগ */
@Composable
private fun GroupTick(group: List<HistItem>, selected: Set<HistItem>, side: Int) {
    val all = selected.containsAll(group)
    val some = group.any { it in selected }
    val shape = RoundedCornerShape((side * .3f).dp)
    Box(
        Modifier.padding(start = 10.dp).size(side.dp).clip(shape).background(if (all) ACCC else Color.Transparent)
            .border(if (side > 16) 2.dp else 1.5.dp, if (some) ACCC else DIMC, shape),
        Alignment.Center
    ) {
        if (all) Icon(Icons.Default.Check, null, Modifier.size((side * .75f).dp), tint = Color.White)
        else if (some) Box(Modifier.size((side - 10).dp, 2.dp).background(ACCC))
    }
}

private fun Modifier.boxed(radius: Int) = this
    .background(Theme.p.memory, RoundedCornerShape(radius.dp))
    .border(1.dp, Theme.p.line, RoundedCornerShape(radius.dp))

@Composable
private fun Header(
    items: List<HistItem>,
    selected: Set<HistItem>?,
    onSelect: (Set<HistItem>?) -> Unit,
    actions: HistActions
) {
    Row(Modifier.padding(start = 2.dp, end = 2.dp, top = 4.dp).fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(24.dp).clip(RoundedCornerShape(8.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFFFA24A), Color(0xFFF5700A))))
                .clickable { if (selected != null) onSelect(null) else actions.close() },
            Alignment.Center
        ) { LineIcon(BACK_CLOCK, Color.White, Modifier.size(15.dp)) }
        Spacer(Modifier.width(14.dp))
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            if (selected == null) {
                Text("আগের হিসাব", Modifier.alignByBaseline(), color = Theme.p.txt, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Text("${items.size} টি", Modifier.alignByBaseline().padding(start = 8.dp), color = DIMC, fontSize = 14.sp, maxLines = 1)
            } else {
                Text("${selected.size} টি নির্বাচিত", color = Theme.p.txt, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Spacer(Modifier.weight(1f))
                Small(if (selected.size == items.size) "বাদ" else "সব") {
                    onSelect(if (selected.size == items.size) emptySet() else items.toSet())
                }
                Small("বাতিল") { onSelect(null) }
                Spacer(Modifier.width(8.dp))
            }
        }
        val count = selected?.size ?: 0
        Box {
            Box(
                Modifier.size(28.dp).alpha(if (selected != null && count == 0) .45f else 1f)
                    .then(if (selected != null) Modifier.background(RED, RoundedCornerShape(9.dp)) else Modifier.boxed(9))
                    .clip(RoundedCornerShape(9.dp))
                    .clickable {
                        if (selected == null) onSelect(emptySet())
                        else if (count > 0) actions.askDelete()
                    },
                Alignment.Center
            ) { LineIcon(TRASH, if (selected != null) Color.White else Color(0xFFFF6B5E), Modifier.size(16.dp)) }
            if (count > 0) {
                Box(
                    Modifier.align(Alignment.TopEnd).offset(9.5.dp, (-8.5).dp)
                        .background(RED, CircleShape).padding(1.5.dp).height(16.dp).widthIn(min = 16.dp)
                        .background(Color.White, CircleShape).padding(horizontal = 3.dp),
                    Alignment.Center
                ) { Text("$count", color = RED, fontSize = 10.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun Small(label: String, onClick: () -> Unit) {
    Box(
        Modifier.padding(start = 8.dp).height(28.dp).widthIn(min = 32.dp).boxed(9).clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick).padding(horizontal = 9.dp),
        Alignment.Center
    ) { Text(label, color = Theme.p.txt, fontSize = 13.sp, maxLines = 1) }
}

@Composable
private fun Tick(on: Boolean) {
    Box(
        Modifier.size(22.dp).clip(RoundedCornerShape(7.dp))
            .background(if (on) ACCC else Color.Transparent)
            .border(2.dp, if (on) ACCC else DIMC, RoundedCornerShape(7.dp)),
        Alignment.Center
    ) { if (on) Icon(Icons.Default.Check, null, Modifier.size(16.dp), tint = Color.White) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Entry(
    item: HistItem,
    selected: Set<HistItem>?,
    onSelect: (Set<HistItem>?) -> Unit,
    isSwiped: Boolean,
    setSwiped: (HistItem?) -> Unit,
    leaveAt: Int,
    leaveCount: Int,
    actions: HistActions
) {
    val reveal = with(LocalDensity.current) { 76.dp.toPx() }
    var drag by remember(item) { mutableStateOf<Float?>(null) }
    var menu by remember(item) { mutableStateOf(false) }
    val rest = if (isSwiped && selected == null) -reveal else 0f
    // আঙুলের সাথে সাথে চলে, ছাড়লে ০.১৬ সেকেন্ডে বসে
    val animated by animateFloatAsState(
        drag ?: rest, if (drag != null) snap() else tween(160, easing = CubicBezierEasing(0f, 0f, .58f, 1f)), label = "swipe"
    )
    val x = drag ?: animated
    // মোছার অ্যানিমেশন: বামে সরে যায়; একটা হলে ঘরটাও গুটিয়ে যায়
    val out = remember(item) { Animatable(0f) }
    val shrink = remember(item) { Animatable(0f) }
    LaunchedEffect(leaveAt) {
        val easeIn = CubicBezierEasing(.42f, 0f, 1f, 1f)
        if (leaveAt < 0) {
            out.snapTo(0f)
            shrink.snapTo(0f)
        } else if (leaveCount == 1) {
            launch { shrink.animateTo(1f, tween(190)) }
            out.animateTo(1f, tween(160, easing = easeIn))
        } else {
            delay((leaveAt * minOf(70f, 520f / leaveCount)).toLong())
            out.animateTo(1f, tween(260, easing = easeIn))
        }
    }
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current.density
    val on = selected?.contains(item) == true
    val shape = RoundedCornerShape(14.dp)

    Box(
        Modifier.fillMaxWidth()
            .layout { m, c ->
                val p = m.measure(c)
                layout(p.width, (p.height * (1f - shrink.value)).roundToInt()) { p.place(0, 0) }
            }
            .graphicsLayer { alpha = 1f - shrink.value }
            .padding(bottom = 8.dp)
    ) {
        if (x < -1f) {
            Box(
                Modifier.matchParentSize().alpha((-x / (12 * density)).coerceIn(0f, 1f)).padding(vertical = 1.dp).clip(RoundedCornerShape(13.dp)).background(RED)
                    .clickable { setSwiped(null); actions.delete(listOf(item)) }
                    .padding(end = 26.dp),
                Alignment.CenterEnd
            ) { LineIcon(TRASH, Color.White, Modifier.size(24.dp)) }
        }
        Row(
            Modifier.fillMaxWidth()
                .graphicsLayer {
                    translationX = x - out.value * 1.1f * size.width
                    alpha = if (leaveCount > 1 && leaveAt >= 0) 1f - out.value else 1f
                }
                .clip(shape)
                .background(ITEM)
                // ছোঁয়ার সময় ঘরটা একটু উজ্জ্বল হয়
                .drawWithContent {
                    drawContent()
                    if (pressed) drawRect(Color.White.copy(alpha = .07f))
                }
                .border(2.dp, if (on) ACCC else Color.Transparent, shape)
                .pointerInput(item, selected == null, isSwiped) {
                    if (selected != null) return@pointerInput
                    var pos = 0f
                    val tracker = VelocityTracker()
                    detectHorizontalDragGestures(
                        onDragStart = { pos = if (isSwiped) -reveal else 0f; drag = pos; tracker.resetTracking() },
                        onDragEnd = {
                            // দ্রুত টান দিলেও খোলে বা বন্ধ হয়
                            val speed = tracker.calculateVelocity().x / 1000f / density
                            val open = speed <= .45f && (pos < -reveal * .4f || (speed < -.45f && pos < -14 * density))
                            setSwiped(if (open) item else null)
                            drag = null
                        },
                        onDragCancel = { drag = null }
                    ) { change, amount ->
                        change.consume()
                        tracker.addPosition(change.uptimeMillis, change.position + Offset(pos, 0f))
                        pos = (pos + amount).coerceIn(-reveal * 1.3f, 0f)
                        drag = pos
                    }
                }
                .combinedClickable(
                    interactionSource = source,
                    indication = null,
                    onClick = {
                        if (selected != null) onSelect(if (on) selected - item else selected + item)
                        else if (isSwiped) setSwiped(null)
                        else { setSwiped(null); actions.use(item) }
                    },
                    onLongClick = { if (selected == null) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); menu = true } }
                )
                .padding(start = 15.dp, end = 15.dp, top = 8.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selected != null) {
                Tick(on)
                Spacer(Modifier.width(10.dp))
            }
            // বাঁ পাশে সময়, তার নিচে মোডের ট্যাগ; ডান পাশে হিসাব
            Column(Modifier.alignByBaseline()) {
                Text(clock(item.t), color = HTXT, fontSize = 13.sp)
                if (item.u.isEmpty() && item.x.isEmpty() && !item.e.endsWith("CFT")) {  // টুল থেকে সেভ করা হিসাবে মোড ট্যাগ নেই
                // দোকান মোড অ্যাকসেন্ট রঙে, যাতে এক নজরে আলাদা হয়
                InkChip(Lang.ui(if (HistMode.isShop(item.t)) "দোকান" else "সাধারণ"), if (HistMode.isShop(item.t)) Theme.acc.copy(alpha = .65f) else Theme.p.dim, Modifier.padding(top = 3.dp))
                }
            }
            Column(Modifier.weight(1f).alignByBaseline().padding(start = 10.dp), horizontalAlignment = Alignment.End) {
                    Text(
                        fmtExpr(item.e), Modifier.fillMaxWidth(),
                        color = HTXT, fontSize = 14.5.sp, lineHeight = 18.sp,
                        fontWeight = FontWeight.Normal, textAlign = TextAlign.End
                    )
                if (item.x.isNotEmpty()) Text("= " + item.x, color = HTXT, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
                Text("= " + fmtVal(item.value) + if (item.u.isEmpty()) "" else " " + item.u, color = HTXT, fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                if (item.n.isNotEmpty()) {
                    Text("নোট: " + fmtExpr(item.n) + " = " + fmtVal(item.value), color = DIMC, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End, modifier = Modifier.padding(top = 2.dp))
                }
            }
            DropdownMenu(menu, { menu = false }, Modifier.background(Theme.p.key).widthIn(min = 190.dp)) {
                DropdownMenuItem(text = { Text("ফলাফল কপি", color = Theme.p.txt, fontSize = 17.sp) }, onClick = {
                    menu = false; actions.copy(item.r.replaceFirst("−", "-"))
                })
                DropdownMenuItem(text = { Text("হিসাবসহ কপি", color = Theme.p.txt, fontSize = 17.sp) }, onClick = {
                    menu = false; actions.copy(Lang.ui(fmtExpr(item.e) + " = " + (if (item.x.isEmpty()) "" else item.x + " = ") + fmtVal(item.value) + (if (item.u.isEmpty()) "" else " " + item.u)))
                })
                DropdownMenuItem(text = { Text("মুছুন", color = Color(0xFFFF6B5E), fontSize = 17.sp) }, onClick = {
                    menu = false; actions.delete(listOf(item))
                })
            }
        }
    }
}

/** লেখার আসল অক্ষরের মাপ ধরে চিপের ঠিক মাঝে আঁকে, ফোনের ফন্ট যা-ই হোক */
@Composable
internal fun InkChip(text: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    paint.textSize = with(density) { 10.sp.toPx() }
    paint.color = android.graphics.Color.argb(
        (color.alpha * 255).toInt(), (color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt()
    )
    val ink = android.graphics.Rect()
    paint.getTextBounds(text, 0, text.length, ink)
    val width = with(density) { ink.width().toDp() } + 12.dp
    val height = with(density) { ink.height().toDp() } + 8.dp
    androidx.compose.foundation.Canvas(
        modifier.size(width, height)
            .border(1.dp, color.copy(alpha = .45f), RoundedCornerShape(50))
            .semantics { contentDescription = text }
    ) {
        drawContext.canvas.nativeCanvas.drawText(text, center.x - ink.exactCenterX(), center.y - ink.exactCenterY(), paint)
    }
}
