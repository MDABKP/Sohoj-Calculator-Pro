package com.mycalc.app

import android.content.*
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.graphics.graphicsLayer
import java.math.BigDecimal
import kotlinx.coroutines.launch
import java.math.MathContext

private fun tr(bn: String, en: String) = if (Lang.en) en else bn
private class U(val bn: String, val en: String, val f: Double) { val name get() = tr(bn, en) }

private fun units(vararg s: String) = s.map { it.split("|").let { p -> U(p[0], p[1], p[2].toDouble()) } }

private val WEIGHT = units("মিলিগ্রাম|Milligram|0.001", "রতি|Ratti|0.1215", "আনা|Ana|0.729", "গ্রাম|Gram|1", "ভরি / তোলা|Bhori / Tola|11.664",
    "আউন্স|Ounce|28.349523125", "ছটাক|Chhatak|58.32", "পোয়া|Poa|233.28", "পাউন্ড|Pound|453.59237", "সের|Seer|933.12", "কেজি|Kg|1000",
    "মণ|Maund|37324.8", "কুইন্টাল|Quintal|100000", "মেট্রিক টন|Metric ton|1000000")
// প্রচলিত নিয়ম: ১ মণ = ৪০ কেজি, ১ পোয়া = ২৫০ গ্রাম
private val WEIGHT_COMMON = WEIGHT.map { when (it.en) { "Maund" -> U(it.bn, it.en, 40000.0); "Poa" -> U(it.bn, it.en, 250.0); else -> it } }
private val LENGTH = units("মিলিমিটার|Millimetre|0.001", "সেন্টিমিটার|Centimetre|0.01", "ইঞ্চি|Inch|0.0254", "গিরা|Gira|0.05715", "ফুট|Foot|0.3048",
    "হাত|Hat|0.4572", "গজ|Yard|0.9144", "মিটার|Metre|1", "রশি|Rashi|5.0292", "কিলোমিটার|Kilometre|1000", "মাইল|Mile|1609.344")
private val LIQUID = units("মিলিলিটার|Millilitre|0.001", "চা চামচ|Teaspoon|0.00492892159375", "টেবিল চামচ|Tablespoon|0.01478676478125",
    "কাপ (US)|Cup (US)|0.2365882365", "লিটার|Litre|1", "গ্যালন (US)|Gallon (US)|3.785411784", "গ্যালন (UK)|Gallon (UK)|4.54609", "ঘনমিটার|Cubic metre|1000")
private val TIME = units("পিকোসেকেন্ড|Picosecond|1e-12", "ন্যানোসেকেন্ড|Nanosecond|1e-9", "মাইক্রোসেকেন্ড|Microsecond|1e-6", "মিলিসেকেন্ড|Millisecond|0.001",
    "সেকেন্ড|Second|1", "মিনিট|Minute|60", "ঘন্টা|Hour|3600", "দিন|Day|86400", "সপ্তাহ|Week|604800", "মাস|Month|2592000", "বছর|Year|31536000",
    "দশক|Decade|315360000", "শতাব্দী|Century|3153600000", "সহস্রাব্দ|Millennium|31536000000")
private fun data(base: Double) = listOf(U("বিট", "Bit", .125), U("বাইট", "Byte", 1.0)) +
    listOf("KB", "MB", "GB", "TB").mapIndexed { i, n -> U(n, n, Math.pow(base, i + 1.0)) }

private fun sig(x: Double, p: Int) = if (x == 0.0) "0" else
    if (Math.abs(x) >= 1e15) String.format(java.util.Locale.US, "%.6e", x)
    else BigDecimal(x).round(MathContext(p)).stripTrailingZeros().toPlainString()

private fun typed(s: String) = s.map { if (it in '০'..'৯') '0' + (it - '০') else if (it == '−') '-' else it }
    .filter { it.isDigit() || it == '.' || it == '-' }.joinToString("").take(20)

@Composable
private fun Input(v: String, modifier: Modifier, unit: String? = null, onUnit: () -> Unit = {}, set: (String) -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier.height(52.dp).clip(shape).background(Theme.p.key)
            .border(1.5.dp, if (focused) Theme.acc else if (unit == null) Theme.p.txt.copy(alpha = .32f) else Color.Transparent, shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (unit != null) Row(
            Modifier.weight(.48f).fillMaxHeight().clickable(onClick = onUnit).padding(start = 14.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(unit, Modifier.weight(1f), color = Theme.p.txt, fontSize = 15.sp, maxLines = 1)
            Text("›", color = Theme.p.dim, fontSize = 24.sp)
        }
        val side = if (unit == null) TextAlign.Start else TextAlign.End
        BasicTextField(
            if (Lang.bnNum) Lang.ui(v) else v, { set(typed(it)) },
            Modifier.weight(.52f).onFocusChanged { focused = it.isFocused }.padding(start = if (unit == null) 12.dp else 6.dp, end = 16.dp),
            textStyle = TextStyle(color = Theme.p.txt, fontSize = if (unit == null) 18.sp else 22.sp, textAlign = side), singleLine = true,
            cursorBrush = SolidColor(Theme.acc), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth(), if (unit == null) Alignment.CenterStart else Alignment.CenterEnd) {
                    if (v.isEmpty()) Text("0", color = Theme.p.dim, fontSize = 22.sp)
                    inner()
                }
            }
        )
    }
}

@Composable
private fun Pill(label: String, on: Boolean, modifier: Modifier = Modifier, size: Int = 14, pad: Int = 11, onClick: () -> Unit) {
    val tapCtx = androidx.compose.ui.platform.LocalContext.current
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(if (on) Theme.acc else Theme.p.key).clickable { Feedback.tap(tapCtx); onClick() }.padding(horizontal = 10.dp, vertical = pad.dp), Alignment.Center) {
        Text(label, color = if (on) Color.White else Theme.p.txt, fontSize = size.sp, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun CopyShare(text: String) {
    val context = LocalContext.current
    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Act("কপি", Modifier.weight(1f)) {
            (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("result", Lang.ui(text)))
            Toast.makeText(context, Lang.ui("কপি হয়েছে"), Toast.LENGTH_SHORT).show()
        }
        Act("শেয়ার", Modifier.weight(1f)) {
            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, Lang.ui(text)), null))
        }
    }
}

/** ওজন, দৈর্ঘ্য, তরল, ডেটা ও সময়: একই পাতা, আলাদা ইউনিট */
@Composable
fun ConvertPage(kind: String, onBack: () -> Unit) {
    val tapCtx = androidx.compose.ui.platform.LocalContext.current
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tools", Context.MODE_PRIVATE) }
    var common by remember { mutableStateOf(prefs.getBoolean("wtcommon", true)) }
    var base by remember { mutableStateOf(prefs.getInt("dbbase", 1024)) }
    val list = when (kind) { "wt" -> if (common) WEIGHT_COMMON else WEIGHT; "len" -> LENGTH; "vl" -> LIQUID; "db" -> data(base.toDouble()); else -> TIME }
    val def = when (kind) { "wt" -> 10 to (if (common) 11 else 9); "len" -> 7 to 4; "vl" -> 4 to 0; "db" -> 4 to 3; else -> 6 to 5 }
    val key = kind + if (kind == "wt" && common) "c" else ""
    var unit by remember(key) { mutableStateOf(listOf(prefs.getInt("u1$key", def.first), prefs.getInt("u2$key", def.second))) }
    var value by remember(key) { mutableStateOf(prefs.getString("in_$key", "") ?: "") }
    var src by remember(key) { mutableStateOf(prefs.getInt("side_$key", 0)) }
    // লেখা সংখ্যা মনে রাখে, পাতা থেকে বেরিয়ে ফিরলেও থাকে
    val keep = value
    val side = src
    SideEffect { prefs.edit().putString("in_$key", keep).putInt("side_$key", side).putBoolean("wtcommon", common).apply() }
    fun pick(i: Int, u: Int) {
        unit = unit.toMutableList().also { it[i] = u }
        prefs.edit().putInt("u${i + 1}$key", u).apply()
    }
    val v = value.toDoubleOrNull()
    val max = if (kind == "db") 1e15 else 1e12
    val error = if (value.isEmpty() || value == ".") "" else if (v == null || v < 0) "সঠিক সংখ্যা লিখুন" else if (v > max) "সংখ্যাটি অনেক বড়" else ""
    val g = if (v != null && error.isEmpty()) v * list[unit[src]].f else null
    fun shown(i: Int) = if (i == src) value else if (g == null) "" else sig(g / list[unit[i]].f, 12)
    val prec = if (kind == "db") 12 else 8
    fun nice(x: Double) = fmtNum(sig(x, prec))
    val title = when (kind) {
        "wt" -> tr("ওজন রূপান্তর", "Weight converter"); "len" -> tr("দৈর্ঘ্য রূপান্তর", "Length converter")
        "vl" -> tr("তরল রূপান্তর", "Liquid converter"); "db" -> tr("ডেটা রূপান্তর", "Data converter"); else -> tr("সময় রূপান্তর", "Time converter")
    }
    val what = when (kind) { "wt" -> "ওজন"; "len" -> "দৈর্ঘ্য"; "time" -> "সময়"; else -> "পরিমাণ" }
    val whatEn = when (kind) { "wt" -> "a weight"; "len" -> "a length"; "time" -> "a time"; else -> "an amount" }
    val note = when (kind) {
        "wt" -> if (common) tr("প্রচলিত নিয়ম: 1 মণ = 40 কেজি = 160 পোয়া = 40000 গ্রাম\n1 কেজি = 4 পোয়া = 0.025 মণ  ·  1 পোয়া = 250 গ্রাম\n1 সের = 933.12 গ্রাম = 16 ছটাক (1 সের ≠ 4 পোয়া)  ·  1 ছটাক = 58.32 গ্রাম\n40 কেজি = 42.866941 সের (1 মণ ≠ 40 সের)",
            "Common rule: 1 maund = 40 kg = 160 poa = 40000 g\n1 kg = 4 poa = 0.025 maund  ·  1 poa = 250 g\n1 seer = 933.12 g = 16 chhatak (1 seer ≠ 4 poa)  ·  1 chhatak = 58.32 g\n40 kg = 42.866941 seer (1 maund ≠ 40 seer)")
            else tr("1 ভরি = 1 তোলা = 11.664 গ্রাম = 16 আনা  ·  1 আনা = 6 রতি\n1 সের = 80 ভরি = 933.12 গ্রাম = 4 পোয়া = 16 ছটাক  ·  1 মণ = 40 সের",
            "1 bhori = 1 tola = 11.664 g = 16 ana  ·  1 ana = 6 ratti\n1 seer = 80 bhori = 933.12 g = 4 poa = 16 chhatak  ·  1 maund = 40 seer")
        "len" -> tr("1 গজ = 36 ইঞ্চি = 2 হাত = 16 গিরা\n1 হাত = 18 ইঞ্চি = 8 গিরা  ·  1 গিরা = 2.25 ইঞ্চি\n1 রশি = 16.5 ফুট  ·  1 ফুট = 12 ইঞ্চি",
            "1 yard = 36 in = 2 hat = 16 gira\n1 hat = 18 in = 8 gira  ·  1 gira = 2.25 in\n1 rashi = 16.5 ft  ·  1 ft = 12 in")
        "vl" -> tr("1 লিটার = 1000 মিলিলিটার  ·  1 ঘনমিটার = 1000 লিটার\n1 গ্যালন (US) = 3.785 লিটার  ·  1 গ্যালন (UK) = 4.546 লিটার\n1 কাপ (US) = 236.59 মিলি  ·  1 টেবিল চামচ = 3 চা চামচ",
            "1 litre = 1000 ml  ·  1 cubic metre = 1000 litres\n1 gallon (US) = 3.785 litres  ·  1 gallon (UK) = 4.546 litres\n1 cup (US) = 236.59 ml  ·  1 tablespoon = 3 teaspoons")
        "db" -> tr("1 বাইট = 8 বিট  ·  1 KB = $base বাইট\n1 MB = $base KB  ·  1 GB = $base MB  ·  1 TB = $base GB",
            "1 byte = 8 bit  ·  1 KB = $base bytes\n1 MB = $base KB  ·  1 GB = $base MB  ·  1 TB = $base GB")
        else -> tr("1 সেকেন্ড = 1000 মিলিসেকেন্ড  ·  1 মিলিসেকেন্ড = 1000 মাইক্রোসেকেন্ড\n1 মাইক্রোসেকেন্ড = 1000 ন্যানোসেকেন্ড  ·  1 ন্যানোসেকেন্ড = 1000 পিকোসেকেন্ড\n1 মিনিট = 60 সেকেন্ড  ·  1 ঘন্টা = 60 মিনিট\n1 দিন = 24 ঘন্টা  ·  1 সপ্তাহ = 7 দিন\n1 মাস = 30 দিন  ·  1 বছর = 365 দিন\n1 দশক = 10 বছর  ·  1 শতাব্দী = 100 বছর  ·  1 সহস্রাব্দ = 1000 বছর",
            "1 s = 1000 ms  ·  1 ms = 1000 µs\n1 µs = 1000 ns  ·  1 ns = 1000 ps\n1 min = 60 s  ·  1 hour = 60 min\n1 day = 24 hours  ·  1 week = 7 days\n1 month = 30 days  ·  1 year = 365 days\n1 decade = 10 years  ·  1 century = 100 years  ·  1 millennium = 1000 years")
    }
    PageLanguage(prefs, "sl_$kind")
    val fields: @Composable ColumnScope.() -> Unit = {
        if (kind == "wt") Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(tr("প্রচলিত নিয়ম", "Common"), common, Modifier.weight(1f).height(42.dp)) { common = true }
            Pill(tr("ঐতিহ্যবাহী", "Traditional"), !common, Modifier.weight(1f).height(42.dp)) { common = false }
        }
        Text(tr("যেকোনো ঘরে $what লিখুন ও ইউনিট বাছুন", "Enter $whatEn in either box and choose units"), color = Theme.p.txt.copy(alpha = .85f), fontSize = 15.sp)
        Box(contentAlignment = Alignment.Center) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(2) { i ->
                    Input(shown(i), Modifier.fillMaxWidth(), list[unit[i]].name, {
                        PickSheet.request = PickRequest(tr("ইউনিট বাছুন", "Choose unit"), list.mapIndexed { k, u -> k to u.name }, unit[i], unit[i]) { pick(i, it) }
                    }) { src = i; value = it.replace("-", "") }
                }
            }
            // দুই ঘরের মাঝের গোল অদলবদল বোতাম
            val bounce = remember { androidx.compose.animation.core.Animatable(1f) }
            val scope = rememberCoroutineScope()
            Box(Modifier.size(40.dp).graphicsLayer { scaleX = bounce.value; scaleY = bounce.value }.clip(CircleShape).background(Theme.p.key).border(3.dp, Theme.p.bg, CircleShape).clickable {
                val a = unit[0]; val b = unit[1]
                Feedback.tap(tapCtx); pick(0, b); pick(1, a); src = 1 - src
                // বলটা একটু বড় হয়ে লাফিয়ে আগের মাপে ফেরে
                scope.launch {
                    bounce.animateTo(1.25f, androidx.compose.animation.core.tween(90))
                    bounce.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = .35f, stiffness = 500f))
                }
            }, Alignment.Center) { LineIcon("M8 4v16M8 4L4 8M8 4l4 4M16 20V4M16 20l-4-4M16 20l4-4", Theme.acc, Modifier.size(22.dp)) }
        }
    }
    ToolPage(title, onBack, pinned = { if (kind == "wt") fields() }, trailing = { LangPill(prefs, "sl_$kind") }) {
        if (kind != "wt") fields()
        if (kind == "db") Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1024 to tr("1024 (কম্পিউটার)", "1024 (computer)"), 1000 to tr("1000 (স্টোরেজ)", "1000 (storage)")).forEach { (b, name) ->
                Pill(name, base == b, Modifier.weight(1f).height(36.dp), size = 12, pad = 4) { base = b; prefs.edit().putInt("dbbase", b).apply() }
            }
        }
        if (error.isNotEmpty()) Text(error, color = Theme.acc, fontSize = 15.sp)
        if (g != null) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Theme.p.panel).padding(18.dp)) {
            list.forEachIndexed { k, u ->
                if (k > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Theme.p.line))
                val color = if (k == unit[1 - src]) Theme.acc else Theme.p.txt
                Row(Modifier.clickable { pick(1 - src, k) }.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(u.name, Modifier.weight(1f), color = color, fontSize = 17.sp)
                    Text(nice(g / u.f), color = color, fontSize = 17.sp)
                }
            }
            CopyShare((listOf("${nice(v!!)} ${list[unit[src]].name} =") +
                list.indices.filter { it != unit[src] }.map { "${nice(g / list[it].f)} ${list[it].name}" }).joinToString("\n"))
        }
        Text(note, color = Theme.p.dim, fontSize = 13.sp, lineHeight = 21.sp)
    }
}

@Composable
fun TempPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tools", Context.MODE_PRIVATE) }
    var src by remember { mutableStateOf(prefs.getInt("side_temp", 0)) }
    var value by remember { mutableStateOf(prefs.getString("in_temp", "") ?: "") }
    val keep = value
    val side = src
    SideEffect { prefs.edit().putString("in_temp", keep).putInt("side_temp", side).apply() }
    val v = value.toDoubleOrNull()
    val c = v?.let { if (src == 0) it else if (src == 1) (it - 32) * 5 / 9 else it - 273.15 }
    val error = if (value in listOf("", "-", ".", "-.")) "" else if (v == null || c == null) "সঠিক সংখ্যা লিখুন"
        else if (Math.abs(v) > 1e9) "সংখ্যাটি অনেক বড়"
        else if (c < -273.15 - 1e-9) tr("পরম শূন্যের (−273.15°C) নিচে তাপমাত্রা সম্ভব নয়", "Temperature below absolute zero (−273.15°C) is not possible") else ""
    val all = if (c != null && error.isEmpty()) listOf(c, c * 9 / 5 + 32, c + 273.15) else null
    // দশমিকের ২ ঘর; অর্ধেক হলে শূন্য থেকে দূরে যায়, তাই ধনাত্মক ও ঋণাত্মক একই নিয়মে রাউন্ড হয়
    // (আগে ১২ অঙ্কে ছেঁটে নেওয়া হয়, যাতে ভগ্নাংশের সূক্ষ্ম ভুল ফল না বদলায়)
    fun round(x: Double) = BigDecimal.valueOf(x).round(MathContext(12)).setScale(2, java.math.RoundingMode.HALF_UP)
        .let { if (it.signum() == 0) "0" else it.stripTrailingZeros().toPlainString() }
    PageLanguage(prefs, "sl_temp")
    ToolPage(tr("তাপমাত্রা রূপান্তর", "Temperature converter"), onBack, trailing = { LangPill(prefs, "sl_temp") }) {
        listOf(tr("সেলসিয়াস (°C)", "Celsius (°C)"), tr("ফারেনহাইট (°F)", "Fahrenheit (°F)"), tr("কেলভিন (K)", "Kelvin (K)")).forEachIndexed { i, label ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(label, color = Theme.p.txt.copy(alpha = .85f), fontSize = 15.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val shown = if (i == src) value else all?.let { round(it[i]) } ?: ""
                    Input(shown, Modifier.weight(1f)) { src = i; value = it }
                    if (i < 2) Box(Modifier.height(52.dp).clip(RoundedCornerShape(14.dp)).background(Theme.p.key).clickable { value = if (shown.startsWith("-")) shown.drop(1) else "-$shown"; src = i
                    }.padding(horizontal = 18.dp), Alignment.Center) { Text("±", color = Theme.acc, fontSize = 20.sp) }
                }
            }
        }
        if (error.isNotEmpty()) Text(error, color = Theme.acc, fontSize = 15.sp)
        if (all != null) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Theme.p.panel).padding(18.dp)) {
            val line = "${round(all[0])}°C = ${round(all[1])}°F = ${round(all[2])} K".replace("-", "−")
            Text(line, color = Theme.acc, fontSize = 24.sp)
            CopyShare(line)
        }
        listOf(Triple("বরফ জমে", "Freezing", 0), Triple("ঘরের তাপমাত্রা", "Room", 25), Triple("শরীর", "Body", 37), Triple("পানি ফোটে", "Boiling", 100))
            .chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { (bn, en, t) ->
                        Box(Modifier.clip(RoundedCornerShape(14.dp)).background(Theme.p.key).clickable { src = 0; value = "$t" }.padding(horizontal = 14.dp, vertical = 9.dp)) {
                            Text("${tr(bn, en)} $t°C", color = Theme.p.dim, fontSize = 15.sp)
                        }
                    }
                }
            }
        Text(tr("সূত্র: °F = °C × 9/5 + 32  ·  K = °C + 273.15", "Formula: °F = °C × 9/5 + 32  ·  K = °C + 273.15"), color = Theme.p.dim, fontSize = 13.sp)
    }
}
