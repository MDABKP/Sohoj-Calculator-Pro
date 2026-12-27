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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ACCENTS = listOf(0xFFF5900A, 0xFF3A9BFF, 0xFF2ECC71, 0xFFE84A8A, 0xFFF1C40F, 0xFF9B6BFF, 0xFFD9731A)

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
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Theme.p.key).clickable(onClick = onBack),
                    Alignment.Center
                ) { LineIcon("M15 5l-7 7 7 7", Theme.p.txt, Modifier.size(24.dp)) }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.size(34.dp).background(Brush.linearGradient(listOf(Color(0xFFA7ACB8), Color(0xFF6B707C))), RoundedCornerShape(10.dp)), Alignment.Center) {
                    LineIcon("M12 6a2 2 0 1 0 4 0a2 2 0 1 0-4 0 M4 6h8 M16 6h4 M6 12a2 2 0 1 0 4 0a2 2 0 1 0-4 0 M4 12h2 M10 12h10 M15 18a2 2 0 1 0 4 0a2 2 0 1 0-4 0 M4 18h11 M19 18h1", Color.White, Modifier.size(21.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text("সেটিংস", color = Theme.p.txt, fontSize = 20.sp, fontWeight = FontWeight.Medium)
            }
            Column(
                Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Group("সাউন্ড ও ভাইব্রেশন", "সাউন্ড · ভলিউম · ভাইব্রেশন", 0xFFFF8A9A, 0xFFE5334F,
                    "M11 5L6 9H3v6h3l5 4V5z M15.5 8.5a5 5 0 0 1 0 7 M18.5 5.5a9 9 0 0 1 0 13", openGroup == "snd", { toggle("snd") }) {
                    Toggle("সাউন্ড", Cfg.snd) { Cfg.snd = it; Cfg.save(); if (it) Feedback.beep() }
                    Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("ভলিউম", color = Theme.p.txt, fontSize = 15.sp)
                        Slider(
                            Cfg.vol.toFloat(), { Cfg.vol = it.toInt() }, Modifier.weight(1f).padding(horizontal = 10.dp),
                            enabled = Cfg.snd, valueRange = 0f..100f,
                            onValueChangeFinished = { Cfg.save(); Feedback.beep() },
                            colors = SliderDefaults.colors(thumbColor = Theme.acc, activeTrackColor = Theme.acc)
                        )
                        Text("${Cfg.vol}%", color = Theme.p.dim, fontSize = 13.sp)
                    }
                    Drop("সাউন্ডের ধরন", SOUNDS.firstOrNull { it.id == Cfg.st }?.label ?: "", list == "snd", { flip("snd") }) {
                        SOUNDS.forEach { x ->
                            when (x.id) { "click" -> Label("যান্ত্রিক"); "tick" -> Label("নরম"); "bubble" -> Label("সুরেলা") }
                            Choice(x.label, x.note, Cfg.st == x.id, Cfg.snd, {
                                val old = Cfg.st
                                Cfg.st = x.id; Feedback.beep(); Cfg.st = old
                            }) { Cfg.st = x.id; Cfg.save(); Feedback.beep() }
                        }
                    }
                    Toggle("ভাইব্রেশন", Cfg.vib) { Cfg.vib = it; Cfg.save() }
                }
                Group("থিম", "ডার্ক · লাইট · রঙিন", 0xFF4EE0B4, 0xFF12A07A,
                    "M12 3a9 9 0 1 0 0 18c1 0 1.5-.8 1.5-1.5 0-.8-.5-1.2-.5-2 0-1 .8-1.5 1.5-1.5H17a4 4 0 0 0 4-4c0-5-4-9-9-9z M8 11h.01M12 8h.01M16 11h.01", openGroup == "th", { toggle("th") }) {
                    ThemeGrid()
                }
                Group("কী ইফেক্ট", "কী ইফেক্ট · কালার", 0xFFB69CFF, 0xFF6A4CF0,
                    "M7 10h10a3 3 0 0 1 3 3v4a3 3 0 0 1-3 3h-10a3 3 0 0 1-3-3v-4a3 3 0 0 1 3-3z M9 15h6 M12 3v3 M5.5 5.5l1.8 1.8 M18.5 5.5l-1.8 1.8", openGroup == "key", { toggle("key") }) {
                    Toggle("কী ইফেক্ট", Cfg.flash, "বাটন চাপলে রঙ ঝলকাবে") { Cfg.flash = it; Cfg.save() }
                    Text("কী ইফেক্ট কালার", Modifier.padding(start = 16.dp, top = 6.dp), color = Theme.p.txt, fontSize = 15.sp)
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        ACCENTS.forEach { c ->
                            val on = Theme.acc == Color(c)
                            Box(
                                Modifier.size(34.dp).border(2.5.dp, if (on) Theme.p.txt else Color.Transparent, CircleShape)
                                    .padding(5.dp).clip(CircleShape).background(Color(c)).clickable { Cfg.setAccent(Theme.p.id, c) }
                            )
                        }
                    }
                }
                Group("অ্যানিমেশন", "স্টার্টআপ · মেনু · ফলাফল · মুছা", 0xFFFFC24A, 0xFFF5900A,
                    "M12 3l1.8 4.7L18.5 9.5l-4.7 1.8L12 16l-1.8-4.7L5.5 9.5l4.7-1.8L12 3z M19 15l.8 2.2L22 18l-2.2.8L19 21l-.8-2.2L16 18l2.2-.8L19 15z", openGroup == "ani", { toggle("ani") }) {
                    val starts = listOf("off" to "বন্ধ", "logo" to "লোগো", "keys" to "কি বসা", "bloom" to "ফুল ফোটা", "morph" to "রূপান্তর")
                    Drop("স্টার্টআপ অ্যানিমেশন", starts.firstOrNull { it.first == Cfg.ia }?.second ?: "", list == "intro", { flip("intro") }) {
                        starts.forEach { (id, name) -> Choice(name, "", Cfg.ia == id) { Cfg.ia = id; Cfg.save() } }
                    }
                    val speeds = listOf("fast" to "দ্রুত", "normal" to "স্বাভাবিক", "slow" to "ধীর")
                    Drop("মেনু মোশন", speeds.firstOrNull { it.first == Cfg.mk }?.second ?: "", list == "menu", { flip("menu") }) {
                        speeds.forEach { (id, name) -> Choice(name, "", Cfg.mk == id) { Cfg.mk = id; Cfg.save() } }
                    }
                    Toggle("ফলাফলের নড়াচড়া", Cfg.rpe, "= চাপলে ফলাফল ওপরে উঠে আসবে") { Cfg.rpe = it; Cfg.save() }
                    Toggle("মুছার নড়াচড়া", Cfg.rpb, "⌫ চাপলে সংখ্যা মুছার নড়াচড়া দেখাবে") { Cfg.rpb = it; Cfg.save() }
                }
                Group("ভাষা", "ভাষা · বাংলা সংখ্যা", 0xFF7D8BFF, 0xFF4A52E0,
                    "M3 12a9 9 0 1 0 18 0a9 9 0 0 0-18 0 M3 12h18 M12 3a14 14 0 0 1 0 18a14 14 0 0 1 0-18z", openGroup == "lng", { toggle("lng") }) {
                    Drop("ভাষা", if (Lang.en) "English" else "বাংলা", list == "lang", { flip("lang") }) {
                        Choice("বাংলা", "", !Lang.en) { Lang.setEnglish(false) }
                        Choice("English", "", Lang.en) { Lang.setEnglish(true) }
                    }
                    if (!Lang.en) Toggle("বাংলা সংখ্যা", Lang.bnNum) { Lang.setBnNumbers(it) }
                }
                Group("কমার ধরন", if (Cfg.cg == "intl") "আন্তর্জাতিক" else "লাখ-কোটি", 0xFFFF7EB3, 0xFFD6336C,
                    "M8 17c0 2-1 3-2 3 M8 16h.01 M16 17c0 2-1 3-2 3 M16 16h.01 M7 5l2-1v7 M14 5a2 2 0 0 1 4 0c0 2-4 4-4 6h4", openGroup == "num", { toggle("num") }) {
                    Choice("লাখ-কোটি", "1,00,00,000", Cfg.cg != "intl") { Cfg.cg = "lakh"; Cfg.save() }
                    Choice("আন্তর্জাতিক", "10,000,000", Cfg.cg == "intl") { Cfg.cg = "intl"; Cfg.save() }
                }
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Theme.p.key)
                        .clickable {
                            if (armed) {
                                Cfg.reset()
                                Toast.makeText(context, Lang.ui("ডিফল্ট সেটিংসে ফেরানো হয়েছে"), Toast.LENGTH_SHORT).show()
                            }
                            armed = !armed
                        }.padding(14.dp), Alignment.Center
                ) { Text(if (armed) "নিশ্চিত? আবার চাপুন" else "ডিফল্ট সেটিংসে ফেরান", color = Color(0xFFFF6B5E), fontSize = 15.sp) }
                Spacer(Modifier.height(30.dp))
            }
        }
    }
}

@Composable
private fun Group(
    title: String, summary: String, from: Long, to: Long, icon: String, open: Boolean,
    onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Theme.p.key)) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(34.dp).background(Brush.linearGradient(listOf(Color(from), Color(to))), RoundedCornerShape(10.dp)),
                Alignment.Center
            ) { LineIcon(icon, Color.White, Modifier.size(21.dp)) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title, color = Theme.p.txt, fontSize = 17.sp)
                Text(summary, color = Theme.p.dim, fontSize = 12.sp)
            }
            LineIcon(if (open) "M6 15l6-6 6 6" else "M6 9l6 6 6-6", Theme.p.dim, Modifier.size(18.dp))
        }
        AnimatedVisibility(open) { Column(Modifier.fillMaxWidth().padding(bottom = 6.dp), content = content) }
    }
}

@Composable
private fun Label(text: String) = Text(text, Modifier.padding(start = 16.dp, top = 4.dp), color = Theme.p.dim, fontSize = 13.sp)

@Composable
private fun Toggle(label: String, on: Boolean, note: String = "", change: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { change(!on) }.padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Theme.p.txt, fontSize = 16.sp)
            if (note.isNotEmpty()) Text(note, color = Theme.p.dim, fontSize = 12.sp)
        }
        Switch(on, change, colors = SwitchDefaults.colors(checkedTrackColor = Theme.acc, checkedThumbColor = Color.White))
    }
}

@Composable
private fun Choice(label: String, note: String, on: Boolean, enabled: Boolean = true, play: (() -> Unit)? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().alpha(if (enabled) 1f else .45f).clickable(enabled = enabled, onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = if (on) Theme.acc else Theme.p.txt, fontSize = 15.sp)
            if (note.isNotEmpty()) Text(note, color = Theme.p.dim, fontSize = 12.sp)
        }
        if (play != null) Box(Modifier.padding(end = 10.dp).size(30.dp).clip(CircleShape).background(Theme.p.panel).clickable(onClick = play), Alignment.Center) {
            Text("▶", color = Theme.p.txt, fontSize = 11.sp)
        }
        Box(Modifier.size(20.dp), Alignment.Center) { if (on) LineIcon("M5 12l5 5L19 7", Theme.acc, Modifier.size(20.dp)) }
    }
}

/** চাপলে খোলে: নাম, বর্তমান মান ও তালিকা */
@Composable
private fun Drop(title: String, value: String, open: Boolean, onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), color = Theme.p.txt, fontSize = 16.sp)
        Text(value, Modifier.padding(end = 8.dp), color = Theme.p.dim, fontSize = 13.sp)
        LineIcon(if (open) "M6 15l6-6 6 6" else "M6 9l6 6 6-6", Theme.p.dim, Modifier.size(16.dp))
    }
    AnimatedVisibility(open) { Column(Modifier.fillMaxWidth().background(Theme.p.txt.copy(alpha = .05f)), content = content) }
}

@Composable
private fun ThemeGrid() {
    Column(Modifier.fillMaxWidth().padding(6.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        THEMES.chunked(5).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { t ->
                    val on = Theme.p.id == t.id
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { Theme.choose(t.id) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            Modifier.size(46.dp).border(2.5.dp, if (on) Theme.acc else Color.Transparent, CircleShape)
                                .padding(5.dp).clip(CircleShape).background(Brush.linearGradient(t.swatch))
                                .border(1.dp, Color.Gray.copy(alpha = .7f), CircleShape)
                        )
                        Text(
                            t.label, Modifier.padding(top = 5.dp), color = if (on) Theme.p.txt else Theme.p.dim,
                            fontSize = 11.5.sp, lineHeight = 14.sp, textAlign = TextAlign.Center,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}
