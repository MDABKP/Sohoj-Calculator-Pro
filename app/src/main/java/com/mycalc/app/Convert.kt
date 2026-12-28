package com.mycalc.app

import android.content.*
import android.widget.Toast
import androidx.compose.foundation.*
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
import java.math.BigDecimal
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
private fun Input(v: String, modifier: Modifier, set: (String) -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        if (Lang.bnNum) Lang.ui(v) else v, { set(typed(it)) },
        modifier.height(48.dp).clip(shape).background(Theme.p.key).border(1.5.dp, Theme.p.txt.copy(alpha = .32f), shape).padding(horizontal = 12.dp),
        textStyle = TextStyle(color = Theme.p.txt, fontSize = 18.sp), singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        decorationBox = { inner -> Box(Modifier.fillMaxSize(), Alignment.CenterStart) { if (v.isEmpty()) Text("0", color = Theme.p.dim, fontSize = 18.sp); inner() } }
    )
}

@Composable
private fun Pill(label: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(if (on) Theme.acc else Theme.p.key).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 11.dp), Alignment.Center) {
        Text(label, color = if (on) Color.White else Theme.p.txt, fontSize = 14.sp, textAlign = TextAlign.Center)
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
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tools", Context.MODE_PRIVATE) }
    var common by remember { mutableStateOf(true) }
    var base by remember { mutableStateOf(prefs.getInt("dbbase", 1024)) }
    val list = when (kind) { "wt" -> if (common) WEIGHT_COMMON else WEIGHT; "len" -> LENGTH; "vl" -> LIQUID; "db" -> data(base.toDouble()); else -> TIME }
    val def = when (kind) { "wt" -> 10 to (if (common) 11 else 9); "len" -> 7 to 4; "vl" -> 4 to 0; "db" -> 4 to 3; else -> 6 to 5 }
    val key = kind + if (kind == "wt" && common) "c" else ""
    var unit by remember(key) { mutableStateOf(listOf(prefs.getInt("u1$key", def.first), prefs.getInt("u2$key", def.second))) }
    var value by remember { mutableStateOf("") }
    var src by remember { mutableStateOf(0) }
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
    val note = when (kind) {
        "wt" -> if (common) tr("1 মণ = 40 কেজি = 160 পোয়া\n1 পোয়া = 250 গ্রাম  ·  1 সের = 933.12 গ্রাম", "1 maund = 40 kg = 160 poa\n1 poa = 250 g  ·  1 seer = 933.12 g")
            else tr("1 ভরি = 11.664 গ্রাম = 16 আনা  ·  1 আনা = 6 রতি\n1 সের = 80 ভরি  ·  1 মণ = 40 সের", "1 bhori = 11.664 g = 16 ana  ·  1 ana = 6 ratti\n1 seer = 80 bhori  ·  1 maund = 40 seer")
        "len" -> tr("1 গজ = 36 ইঞ্চি = 2 হাত = 16 গিরা\n1 গিরা = 2.25 ইঞ্চি  ·  1 রশি = 16.5 ফুট", "1 yard = 36 in = 2 hat = 16 gira\n1 gira = 2.25 in  ·  1 rashi = 16.5 ft")
        "vl" -> tr("1 লিটার = 1000 মিলিলিটার\n1 টেবিল চামচ = 3 চা চামচ", "1 litre = 1000 ml\n1 tablespoon = 3 teaspoons")
        "db" -> tr("1 বাইট = 8 বিট  ·  1 KB = $base বাইট", "1 byte = 8 bit  ·  1 KB = $base bytes")
        else -> tr("1 মাস = 30 দিন  ·  1 বছর = 365 দিন", "1 month = 30 days  ·  1 year = 365 days")
    }
    PageLanguage(prefs, "sl_$kind")
    ToolPage(title, onBack, trailing = { LangPill(prefs, "sl_$kind") }) {
        if (kind == "wt") Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill(tr("প্রচলিত নিয়ম", "Common"), common, Modifier.weight(1f)) { common = true }
            Pill(tr("ঐতিহ্যবাহী", "Traditional"), !common, Modifier.weight(1f)) { common = false }
        }
        repeat(2) { i ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(.42f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(Theme.p.key)
                    .clickable {
                        PickSheet.request = PickRequest(tr("ইউনিট বাছুন", "Choose unit"), list.mapIndexed { k, u -> k to u.name }, unit[i], unit[i]) { pick(i, it) }
                    }.padding(horizontal = 12.dp), Alignment.CenterStart) { Text(list[unit[i]].name + "  ›", color = Theme.p.txt, fontSize = 16.sp, maxLines = 1) }
                Input(shown(i), Modifier.weight(.58f)) { src = i; value = it.replace("-", "") }
            }
            if (i == 0) Box(Modifier.fillMaxWidth(), Alignment.Center) {
                Pill("⇅", false) {
                    // দুই ঘরের সংখ্যা ও ইউনিট অদলবদল
                    val a = unit[0]; val b = unit[1]
                    pick(0, b); pick(1, a); src = 1 - src
                }
            }
        }
        if (kind == "db") Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1024 to tr("1024 (কম্পিউটার)", "1024 (computer)"), 1000 to tr("1000 (স্টোরেজ)", "1000 (storage)")).forEach { (b, name) ->
                Pill(name, base == b, Modifier.weight(1f)) { base = b; prefs.edit().putInt("dbbase", b).apply() }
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
    var src by remember { mutableStateOf(0) }
    var value by remember { mutableStateOf("") }
    val v = value.toDoubleOrNull()
    val c = v?.let { if (src == 0) it else if (src == 1) (it - 32) * 5 / 9 else it - 273.15 }
    val error = if (value in listOf("", "-", ".", "-.")) "" else if (v == null || c == null) "সঠিক সংখ্যা লিখুন"
        else if (Math.abs(v) > 1e9) "সংখ্যাটি অনেক বড়"
        else if (c < -273.15 - 1e-9) tr("পরম শূন্যের (−273.15°C) নিচে তাপমাত্রা সম্ভব নয়", "Temperature below absolute zero (−273.15°C) is not possible") else ""
    val all = if (c != null && error.isEmpty()) listOf(c, c * 9 / 5 + 32, c + 273.15) else null
    fun round(x: Double) = BigDecimal(Math.floor(x * 100 + .5) / 100).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        .let { if (x * x < .000025) "0" else it }
    PageLanguage(prefs, "sl_temp")
    ToolPage(tr("তাপমাত্রা রূপান্তর", "Temperature converter"), onBack, trailing = { LangPill(prefs, "sl_temp") }) {
        listOf(tr("সেলসিয়াস (°C)", "Celsius (°C)"), tr("ফারেনহাইট (°F)", "Fahrenheit (°F)"), tr("কেলভিন (K)", "Kelvin (K)")).forEachIndexed { i, label ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(label, color = Theme.p.txt.copy(alpha = .85f), fontSize = 15.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val shown = if (i == src) value else all?.let { round(it[i]) } ?: ""
                    Input(shown, Modifier.weight(1f)) { src = i; value = it }
                    if (i < 2) Pill("±", false) { value = if (shown.startsWith("-")) shown.drop(1) else "-$shown"; src = i }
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
                    pair.forEach { (bn, en, t) -> Pill("${tr(bn, en)} $t°C", false, Modifier.weight(1f)) { src = 0; value = "$t" } }
                }
            }
        Text(tr("সূত্র: °F = °C × 9/5 + 32  ·  K = °C + 273.15", "Formula: °F = °C × 9/5 + 32  ·  K = °C + 273.15"), color = Theme.p.dim, fontSize = 13.sp)
    }
}
