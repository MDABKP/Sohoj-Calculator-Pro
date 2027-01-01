package com.mycalc.app

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ACCENTS = listOf(0xFFF5900A, 0xFF3A9BFF, 0xFF2ECC71, 0xFFE84A8A, 0xFFF1C40F, 0xFF9B6BFF, 0xFFD9731A)

// রং থিম থেকে হিসাব করা (পুরোনো অ্যাপের color-mix-এর মতো)
private val card: Color get() = lerp(Theme.p.bg, Theme.p.txt, .105f)
private val shade: Color get() = Color(0x12808080)
private val hair: Color get() = Theme.p.txt.copy(alpha = .05f)

private const val I_SPEAKER = "M15 8a5 5 0 0 1 0 8 M6 15H4a1 1 0 0 1-1-1v-4a1 1 0 0 1 1-1h2l3.5-4.5a.8.8 0 0 1 1.5.5v14a.8.8 0 0 1-1.5.5L6 15z"
private const val I_PALETTE = "M12 3a9 9 0 1 0 0 18c1 0 1.5-.8 1.5-1.5 0-.8-.5-1.2-.5-2 0-1 .8-1.5 1.5-1.5H17a4 4 0 0 0 4-4c0-5-4-9-9-9z M8 11h.01M12 8h.01M16 11h.01"
private const val I_GLOBE = "M3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0 M3 12h18 M12 3a14 14 0 0 1 0 18a14 14 0 0 1 0-18z"

@Composable
fun SettingsScreen(open: Boolean, onBack: () -> Unit) {
    val dx = with(LocalDensity.current) { 100.dp.roundToPx() }
    AnimatedVisibility(
        open,
        enter = slideInHorizontally(tween(Cfg.ms(500))) { dx } + fadeIn(tween(Cfg.ms(500))),
        exit = slideOutHorizontally(tween(Cfg.ms(380))) { dx } + fadeOut(tween(Cfg.ms(380)))
    ) {
        var openGroup by remember { mutableStateOf("") }
        var list by remember { mutableStateOf("") }
        var armed by remember { mutableStateOf(false) }
        val context = LocalContext.current
        LaunchedEffect(armed) { if (armed) { delay(3500); armed = false } }
        fun toggle(k: String) { openGroup = if (openGroup == k) "" else k; list = "" }
        fun flip(k: String) { list = if (list == k) "" else k }
        // Back: আগে খোলা তালিকা, তারপর খোলা ঘর বন্ধ হয়
        BackHandler(open && openGroup.isNotEmpty()) { if (list.isNotEmpty()) list = "" else openGroup = "" }

        Column(
            Modifier.fillMaxSize().background(Theme.p.bg).pointerInput(Unit) {},
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Theme.p.key).clickable(onClick = onBack),
                    Alignment.Center
                ) { LineIcon("M15 5l-7 7 7 7", Theme.p.txt, Modifier.size(24.dp)) }
                Spacer(Modifier.width(10.dp))
                Text("সেটিংস", color = Theme.p.txt, fontSize = 20.sp, fontWeight = FontWeight.Medium)
            }
            Column(
                Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Group("ভাষা", "ভাষা · বাংলা সংখ্যা", 0xFF7D8BFF, 0xFF4A52E0, I_GLOBE, openGroup == "lng", { toggle("lng") }) {
                    SettingRow("ভাষা", "", 0xFF7D8BFF, 0xFF4A52E0, "", mark = "A", onClick = { flip("lang") }) {
                        Value(if (Lang.en) "English" else "বাংলা", list == "lang")
                    }
                    SubList(list == "lang") {
                        Option("বাংলা", "", !Lang.en) { Lang.setEnglish(false) }
                        Option("English", "", Lang.en) { Lang.setEnglish(true) }
                    }
                    Hair()
                    SwitchRow("বাংলা সংখ্যা", "", 0xFF4FD8E8, 0xFF13A6C4, "", Lang.bnNum, mark = "১২") { Lang.setBnNumbers(it) }
                }
                Group(
                    "থিম", "ডার্ক · লাইট · রঙিন", 0xFF4EE0B4, 0xFF12A07A, I_PALETTE,
                    openGroup == "th", { toggle("th") }
                ) { ThemeGrid() }
                Group(
                    "সাউন্ড ও ভাইব্রেশন", "সাউন্ড · ভলিউম · ভাইব্রেশন", 0xFFFF8A9A, 0xFFE5334F,
                    "M11 5L6 9H3v6h3l5 4V5z M15.5 8.5a5 5 0 0 1 0 7 M18.5 5.5a9 9 0 0 1 0 13",
                    openGroup == "snd", { toggle("snd") }
                ) {
                    SwitchRow("সাউন্ড", "", 0xFF5CB0FF, 0xFF2A7DE8, I_SPEAKER, Cfg.snd) {
                        Cfg.snd = it; Cfg.save(); if (it) Feedback.beep()
                    }
                    Hair()
                    SettingRow("ভলিউম", "${Cfg.vol}%", 0xFFB28BFF, 0xFF7A4DF0, I_SPEAKER, dim = !Cfg.snd, grow = false) {
                        VolumeBar(Modifier.weight(1f).padding(start = 36.dp))
                    }
                    Hair()
                    SettingRow("সাউন্ডের ধরন", "", 0xFF7D8BFF, 0xFF4A52E0, "M3 12h2l2-6 4 12 3-9 2 3h5", dim = !Cfg.snd,
                        onClick = { flip("snd") }) {
                        Value(SOUNDS.firstOrNull { it.id == Cfg.st }?.label ?: "", list == "snd")
                    }
                    SubList(list == "snd") {
                        SOUNDS.forEach { x ->
                            when (x.id) { "click" -> Section("যান্ত্রিক"); "tick" -> Section("নরম"); "bubble" -> Section("সুরেলা") }
                            Option(x.label, x.note, Cfg.st == x.id, play = {
                                val old = Cfg.st
                                Cfg.st = x.id; Feedback.beep(); Cfg.st = old
                            }) { Cfg.st = x.id; Cfg.save(); Feedback.beep() }
                        }
                    }
                    Hair()
                    SwitchRow("ভাইব্রেশন", "", 0xFF5FE08A, 0xFF22B455, "M8 6h8v12H8z M4 9v6M20 9v6", Cfg.vib) {
                        Cfg.vib = it; Cfg.save()
                    }
                }
                Group(
                    "হিসাবের নোট", "দেখান বা লুকান", 0xFF5CB0FF, 0xFF2A7DE8, "M6 4h12v16H6z M9 9h6M9 13h6M9 17h3",
                    openGroup == "note", { toggle("note") }
                ) {
                    SwitchRow("হিসাবের নোট দেখান", "ফলাফলের নিচে ও আগের হিসাবে", 0xFF5CB0FF, 0xFF2A7DE8, "M6 4h12v16H6z M9 9h6M9 13h6M9 17h3", Cfg.showNote) {
                        Cfg.showNote = it; Cfg.save()
                    }
                }
                Group(
                    "কমার ধরন", if (Cfg.cg == "intl") "আন্তর্জাতিক" else "লাখ-কোটি", 0xFFFF7EB3, 0xFFD6336C, "",
                    openGroup == "num", { toggle("num") }, mark = "1,2"
                ) {
                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Option("লাখ-কোটি", "1,00,00,000", Cfg.cg != "intl") { Cfg.cg = "lakh"; Cfg.save() }
                        Option("আন্তর্জাতিক", "10,000,000", Cfg.cg == "intl") { Cfg.cg = "intl"; Cfg.save() }
                    }
                }
                Group(
                    "কী ইফেক্ট", "কী ইফেক্ট · কালার", 0xFFB69CFF, 0xFF6A4CF0,
                    "M7 10h10a3 3 0 0 1 3 3v4a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3v-4a3 3 0 0 1 3-3z M9 15h6 M12 3v3M5.5 5.5l1.8 1.8M18.5 5.5l-1.8 1.8",
                    openGroup == "key", { toggle("key") }
                ) {
                    SwitchRow("কী ইফেক্ট", "বাটন চাপলে রঙ ঝলকাবে", 0xFFFFA24A, 0xFFF5700A, "M13 3v7h6l-8 11v-7H5l8-11z", Cfg.flash) {
                        Cfg.flash = it; Cfg.save()
                    }
                    Hair()
                    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Badge(0xFFFFA24A, 0xFFF5700A, I_PALETTE, 28)
                            Text("কী ইফেক্ট কালার", Modifier.padding(start = 12.dp), color = Theme.p.txt, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            ACCENTS.forEach { c ->
                                val on = Theme.acc == Color(c)
                                Box(
                                    Modifier.size(34.dp).clip(CircleShape).background(Color(c))
                                        .border(2.dp, if (on) Theme.p.txt else Color.Transparent, CircleShape)
                                        .clickable { Cfg.setAccent(Theme.p.id, c); Feedback.tap(context) }
                                )
                            }
                        }
                    }
                }
                Group(
                    "অ্যানিমেশন", "স্টার্টআপ · মেনু · ফলাফল · মুছা", 0xFFFFC24A, 0xFFF5900A,
                    "M12 3l1.8 4.7L18.5 9.5l-4.7 1.8L12 16l-1.8-4.7L5.5 9.5l4.7-1.8L12 3z M19 15l.8 2.2L22 18l-2.2.8L19 21l-.8-2.2L16 18l2.2-.8L19 15z",
                    openGroup == "ani", { toggle("ani") }
                ) {
                    val starts = listOf("off" to "বন্ধ", "logo" to "লোগো", "keys" to "কি বসা", "bloom" to "ফুল ফোটা", "morph" to "রূপান্তর")
                    SettingRow("স্টার্টআপ অ্যানিমেশন", "", 0xFFFF7AB0, 0xFFE84A8A, "M7 4v16l13-8z", onClick = { flip("intro") }) {
                        Value(starts.firstOrNull { it.first == Cfg.ia }?.second ?: "", list == "intro")
                    }
                    SubList(list == "intro") {
                        starts.forEach { (id, name) -> Option(name, "", Cfg.ia == id) { Cfg.ia = id; Cfg.save() } }
                    }
                    Hair()
                    val speeds = listOf("fast" to "দ্রুত", "normal" to "স্বাভাবিক", "slow" to "ধীর")
                    SettingRow("মেনু মোশন", "", 0xFFA7ACB8, 0xFF6B707C, "M4 6h16M4 12h16M4 18h10", onClick = { flip("menu") }) {
                        Value(speeds.firstOrNull { it.first == Cfg.mk }?.second ?: "", list == "menu")
                    }
                    SubList(list == "menu") {
                        speeds.forEach { (id, name) -> Option(name, "", Cfg.mk == id) { Cfg.mk = id; Cfg.save() } }
                    }
                    Hair()
                    SwitchRow("ফলাফলের নড়াচড়া", "= চাপলে ফলাফল ওপরে উঠে আসবে", 0xFF5FE08A, 0xFF22B455, "M12 19V5M5 12l7-7 7 7", Cfg.rpe) {
                        Cfg.rpe = it; Cfg.save()
                    }
                    Hair()
                    SwitchRow(
                        "মুছার নড়াচড়া", "⌫ চাপলে সংখ্যা মুছার নড়াচড়া দেখাবে", 0xFFFF8A78, 0xFFE8432E,
                        "M20 6a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H9l-5-6 5-6z M12 10l4 4M16 10l-4 4", Cfg.rpb
                    ) { Cfg.rpb = it; Cfg.save() }
                }
                val red = Color(0xFFEF4D3A)
                Box(
                    Modifier.padding(top = 22.dp, bottom = 8.dp).height(36.dp).clip(RoundedCornerShape(12.dp))
                        .border(1.dp, red, RoundedCornerShape(12.dp))
                        .clickable {
                            if (armed) {
                                Cfg.reset()
                                Toast.makeText(context, Lang.ui("ডিফল্ট সেটিংসে ফেরানো হয়েছে"), Toast.LENGTH_SHORT).show()
                            }
                            armed = !armed
                        }.padding(horizontal = 20.dp),
                    Alignment.Center
                ) {
                    Text(
                        if (armed) "নিশ্চিত? আবার চাপুন" else "ডিফল্ট সেটিংসে ফেরান",
                        color = Color(0xFFF2705F), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/** রঙিন চৌকো আইকন; mark থাকলে আইকনের বদলে লেখা */
@Composable
private fun Badge(from: Long, to: Long, icon: String, side: Int, mark: String = "") {
    Box(
        Modifier.size(side.dp).background(Brush.linearGradient(listOf(Color(from), Color(to))), RoundedCornerShape((side * .3f).dp)),
        Alignment.Center
    ) {
        if (mark.isEmpty()) LineIcon(icon, Color.White, Modifier.size((side * .58f).dp))
        // আইকনের লেখা ভাষা বা সংখ্যার সেটিংসে বদলায় না
        else BasicText(mark, style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun Chevron(open: Boolean) =
    LineIcon(if (open) "M6 9l6 6 6-6" else "M9 6l6 6-6 6", Theme.p.dim, Modifier.size(18.dp))

@Composable
private fun Group(
    title: String, summary: String, from: Long, to: Long, icon: String, open: Boolean,
    onClick: () -> Unit, mark: String = "", content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.padding(bottom = 14.dp).fillMaxWidth().clip(shape).background(card)
            .border(1.dp, Theme.p.txt.copy(alpha = .14f), shape)
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 21.dp, end = 15.dp).height(55.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Badge(from, to, icon, 34, mark)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title, color = if (open) Theme.acc else Theme.p.txt, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
                Text(summary, color = Theme.p.dim, fontSize = 12.5.sp, lineHeight = 17.sp)
            }
            Chevron(open)
        }
        AnimatedVisibility(open) {
            Column(
                Modifier.padding(start = 10.dp, end = 10.dp, bottom = 14.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp)).background(shade),
                content = content
            )
        }
    }
}

@Composable
private fun Hair() = Box(Modifier.fillMaxWidth().height(1.dp).background(hair))

@Composable
private fun SettingRow(
    title: String, note: String, from: Long, to: Long, icon: String, mark: String = "",
    dim: Boolean = false, grow: Boolean = true, onClick: (() -> Unit)? = null, end: @Composable RowScope.() -> Unit
) {
    val press = if (onClick != null && !dim) Modifier.clickable(onClick = onClick) else Modifier
    Row(
        Modifier.fillMaxWidth().alpha(if (dim) .45f else 1f).then(press).heightIn(min = 80.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Badge(from, to, icon, 28, mark)
        Column(Modifier.padding(start = 12.dp, end = 8.dp).then(if (grow) Modifier.weight(1f) else Modifier)) {
            Text(title, color = Theme.p.txt, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
            if (note.isNotEmpty()) Text(note, color = Theme.p.dim, fontSize = 12.sp, lineHeight = 16.sp)
        }
        end()
    }
}

@Composable
private fun SwitchRow(
    title: String, note: String, from: Long, to: Long, icon: String, on: Boolean, mark: String = "", change: (Boolean) -> Unit
) {
    val tapCtx = LocalContext.current
    // "সাউন্ড" সুইচ নিজেই বাজে, তাই সেখানে বাড়তি শব্দ নয়
    SettingRow(title, note, from, to, icon, mark, onClick = { change(!on); if (title != "সাউন্ড") Feedback.tap(tapCtx) }) {
    val x by animateDpAsState(if (on) 23.dp else 3.dp, tween(180), label = "switch")
    Box(Modifier.size(48.dp, 28.dp).background(if (on) Theme.acc else lerp(card, Theme.p.txt, .2f), CircleShape)) {
        Box(Modifier.offset(x = x, y = 3.dp).size(22.dp).shadow(2.dp, CircleShape).background(Color.White, CircleShape))
    }
}
}

@Composable
private fun Value(text: String, open: Boolean) {
    Text(text, Modifier.padding(end = 16.dp), color = Theme.acc, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    Chevron(open)
}

/** ভলিউম: ৫ থেকে ১০০, ৫ করে */
@Composable
private fun VolumeBar(modifier: Modifier) {
    val acc = Theme.acc
    val track = lerp(card, Theme.p.txt, .12f)
    val edge = Theme.p.dim
    Canvas(
        modifier.height(32.dp).pointerInput(Cfg.snd) {
            if (!Cfg.snd) return@pointerInput
            fun set(x: Float) {
                val r = 7.dp.toPx()
                val f = ((x - r) / (size.width - 2 * r)).coerceIn(0f, 1f)
                Cfg.vol = (((5 + f * 95) / 5).roundToInt() * 5).coerceIn(5, 100)
            }
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                set(down.position.x)
                horizontalDrag(down.id) { set(it.position.x); it.consume() }
                Cfg.save()
                Feedback.beep()
            }
        }
    ) {
        val r = 7.dp.toPx()
        val h = 6.dp.toPx()
        val y = size.height / 2
        val x = r + (size.width - 2 * r) * ((Cfg.vol - 5) / 95f).coerceIn(0f, 1f)
        val corner = CornerRadius(h / 2)
        drawRoundRect(track, Offset(0f, y - h / 2), Size(size.width, h), corner)
        drawRoundRect(edge, Offset(0f, y - h / 2), Size(size.width, h), corner, style = Stroke(1.dp.toPx()))
        drawRoundRect(acc, Offset(0f, y - h / 2), Size(x, h), corner)
        drawCircle(acc, r, Offset(x, y))
    }
}

/** ভেতরের তালিকা: বাঁয়ে দাগ */
@Composable
private fun SubList(open: Boolean, content: @Composable ColumnScope.() -> Unit) {
    AnimatedVisibility(open) {
        val rule = Theme.p.dim.copy(alpha = .4f)
        Column(
            Modifier.padding(start = 18.dp, bottom = 8.dp).fillMaxWidth().background(shade)
                .drawBehind { drawRect(rule, size = Size(1.dp.toPx(), size.height)) }
                .padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
private fun Section(text: String) =
    Text(text, Modifier.padding(start = 14.dp, top = 8.dp), color = Theme.p.dim, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)

@Composable
private fun Option(label: String, note: String, on: Boolean, play: (() -> Unit)? = null, onClick: () -> Unit) {
    val tapCtx = LocalContext.current
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Theme.p.bg)
            .border(1.dp, if (on) Theme.acc else Color.Transparent, shape)
            .clickable { onClick(); if (play == null) Feedback.tap(tapCtx) }.heightIn(min = 40.dp).padding(start = 14.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Theme.p.txt, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold)
            if (note.isNotEmpty()) Text(note, color = Theme.p.dim, fontSize = 12.sp, lineHeight = 15.sp)
        }
        if (play != null) Box(
            Modifier.padding(horizontal = 10.dp).size(42.dp).clip(shape).background(Theme.acc).clickable(onClick = play),
            Alignment.Center
        ) { Canvas(Modifier.size(14.dp)) {
            drawPath(Path().apply { moveTo(size.width * .15f, 0f); lineTo(size.width, size.height / 2); lineTo(size.width * .15f, size.height); close() }, Color.White)
        } }
        val ring = if (on) Theme.acc else Theme.p.dim
        Canvas(Modifier.size(22.dp)) {
            drawCircle(ring, size.minDimension / 2 - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
            if (on) drawCircle(ring, 5.dp.toPx())
        }
    }
}

/** থিমের গোল নমুনার রং: কোণাকুণি ভাগ */
private fun swatch(t: Palette): Brush {
    val c = t.swatch
    if (t.id == "cfull") return Brush.sweepGradient(c + c.first())
    val cuts = if (c.size == 3) listOf(0f, .38f, .68f, 1f) else listOf(0f, .34f, .5f, .66f, .82f, 1f)
    val stops = c.flatMapIndexed { i, color -> listOf(cuts[i] to color, cuts[i + 1] to color) }
    return Brush.linearGradient(*stops.toTypedArray())
}

@Composable
private fun ThemeGrid() {
    val tapCtx = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(14.dp)) {
        Text("থিম", color = Theme.p.txt, fontSize = 16.sp)
        THEMES.chunked(5).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                row.forEach { t ->
                    val on = Theme.p.id == t.id
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { Theme.choose(t.id); Feedback.tap(tapCtx) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            Modifier.size(52.dp).border(2.dp, if (on) Theme.acc else Color.Transparent, CircleShape)
                                .padding(5.dp).clip(CircleShape).background(swatch(t))
                                .border(1.dp, Color.Gray.copy(alpha = .7f), CircleShape)
                        )
                        Text(
                            t.label, Modifier.padding(top = 3.dp), color = if (on) Theme.p.txt else Theme.p.dim,
                            fontSize = 11.5.sp, lineHeight = 14.sp, textAlign = TextAlign.Center,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}
