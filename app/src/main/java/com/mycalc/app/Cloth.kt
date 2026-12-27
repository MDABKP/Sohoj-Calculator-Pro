package com.mycalc.app

import android.content.*
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.coroutines.delay

/* হিসাবের নিয়ম পুরোনো অ্যাপের JS থেকে হুবহু */
private data class Row4(val a: String = "", val b: String = "", val p: String = "", val q: String = "")
private data class Tab(val rows: List<Row4> = listOf(Row4()), val rate: String = "")

private fun pn(s: String) = s.toDoubleOrNull() ?: Double.NaN
private fun js(x: Double) = Math.floor(x + 0.5)

internal fun cf(x: Double, d: Int) =
    fmtNum(BigDecimal(js(x * Math.pow(10.0, d.toDouble())) / Math.pow(10.0, d.toDouble()))
        .setScale(d, RoundingMode.HALF_UP).toPlainString().replace(Regex("\\.?0+$"), ""))

private fun whole(n: Long) = fmtNum("$n")

/** ইঞ্চি → গজ, গিরা, ইঞ্চি */
private fun inchText(x: Double): String {
    val u = js(x * 100).toLong()
    val g = u / 3600
    val r = u - g * 3600
    val gi = r / 225
    val ic = (r - gi * 225) / 100.0
    val p = mutableListOf<String>()
    if (g > 0) p += "${whole(g)} গজ"
    if (gi > 0) p += "${whole(gi)} গিরা"
    if (ic > 0) p += "${cf(ic, 2)} ইঞ্চি"
    return if (p.isEmpty()) "0 ইঞ্চি" else p.joinToString(" ")
}

private fun near(x: Double): String {
    val u = js(x * 100).toLong()
    var g = u / 3600
    val r = u - g * 3600
    if (r % 225 == 0L) return ""
    var gi = js(r / 225.0).toLong()
    if (gi >= 16) { g++; gi = 0 }
    val p = mutableListOf<String>()
    if (g > 0) p += "${whole(g)} গজ"
    if (gi > 0) p += "${whole(gi)} গিরা"
    return if (p.isEmpty()) "" else "প্রায় " + p.joinToString(" ")
}

private fun giraText(x: Double): String {
    val u = js(x * 100).toLong()
    val g = u / 1600
    val r = u - g * 1600
    val p = mutableListOf<String>()
    if (g > 0) p += "${whole(g)} গজ"
    if (r > 0) p += "${cf(r / 100.0, 2)} গিরা"
    return if (p.isEmpty()) "0 গিরা" else p.joinToString(" ")
}

private fun value(row: Row4, t: Int): Double? {
    val a = pn(row.a)
    val b = pn(row.b)
    if (t < 2) return if (a > 0 && a < 1e7) a else null
    val x = (if (a.isNaN()) 0.0 else a) * 36 + (if (b.isNaN()) 0.0 else b) * 2.25
    return if (!(a.isNaN() && b.isNaN()) && x > 0 && x < 1e7) x else null
}

private fun rowText(x: Double, t: Int) = when (t) { 0 -> inchText(x); 1 -> giraText(x); else -> cf(x, 2) + " ইঞ্চি" }

private fun source(r: Row4, t: Int) = when (t) {
    0 -> "${r.a} ইঞ্চি"
    1 -> "${r.a} গিরা"
    else -> listOfNotNull(r.a.takeIf { it.isNotEmpty() }?.let { "$it গজ" }, r.b.takeIf { it.isNotEmpty() }?.let { "$it গিরা" }).joinToString(" ")
}

private class RowOut(val value: String = "", val priceLabel: String = "", val price: String = "")
private class Out(
    val rows: List<RowOut>, val n: Int, val big: String, val pair: String, val near: String,
    val stat: String, val price: String, val text: List<String>, val he: String, val hr: String, val hx: String, val hu: String
)

private fun calc(t: Int, d: Tab): Out {
    var tot = 0.0
    var n = 0
    var price = 0.0
    var anyPrice = false
    val lines = mutableListOf<String>()
    val history = mutableListOf<String>()
    val general = pn(d.rate)
    val rows = d.rows.map { row ->
        val one = value(row, t)
        val count = if (row.q.isEmpty()) 1.0 else pn(row.q)
        if (one == null || !(count > 0 && count <= 1e6)) return@map RowOut()
        val x = one * count
        val c = plain(count)
        val pieces = if (count > 1) " × $c পিস" else ""
        tot += x
        n++
        history += (if (t == 2) source(row, 2) else row.a) + if (count > 1) "×$c" else ""
        val result = rowText(x, t)
        var rate = pn(row.p)
        if (!(rate > 0)) rate = if (general > 0) general else 0.0
        var line = "$n) ${source(row, t)}$pieces = $result"
        var label = ""
        var cost = ""
        if (rate > 0) {
            val pr = (if (t == 1) x / 16 else x / 36) * rate
            price += pr
            anyPrice = true
            line += ", দর ৳ ${cf(rate, 2)} = ৳ ${cf(pr, 2)}"
            label = "দাম (৳ ${cf(rate, 2)} প্রতি গজ$pieces)"
            cost = "৳ ${cf(pr, 2)}"
        }
        lines += line
        RowOut("= " + (if (count > 1) "$c পিস = " else "") + result, label, cost)
    }
    val big = rowText(tot, t)
    val approx = if (t == 0) near(tot) else ""
    val stat = when (t) {
        0 -> "মোট ${cf(tot, 2)} ইঞ্চি • ${cf(tot / 36, 3)} গজ • ${cf(tot / 12, 2)} ফুট • ${cf(tot * 0.0254, 3)} মিটার"
        1 -> "মোট ${cf(tot, 2)} গিরা • ${cf(tot / 16, 3)} গজ • ${cf(tot * 2.25, 2)} ইঞ্চি"
        else -> ""
    }
    val text = mutableListOf("কাপড়ের হিসাব")
    text += lines
    text += ""
    if (t == 2) { text += "মোট: ${inchText(tot)}"; text += "মোট: $big" } else {
        text += "মোট: $big"
        if (approx.isNotEmpty()) text += approx
        text += (if (t == 0) "মোট ইঞ্চি: " else "মোট গিরা: ") + cf(tot, 2)
    }
    if (anyPrice) text += "মোট দাম: ৳ ${cf(price, 2)}"
    return Out(
        rows, n, big, if (t == 2) inchText(tot) else "", approx, stat, if (anyPrice) "৳ ${cf(price, 2)}" else "", text,
        "কাপড় " + history.joinToString("+") + when (t) { 0 -> " ইঞ্চি"; 1 -> " গিরা"; else -> " →" },
        BigDecimal(js(tot * 100) / 100).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString(),
        if (t == 1) giraText(tot) else inchText(tot), if (t == 1) "গিরা" else "ইঞ্চি"
    )
}

/** ইংরেজিতে কাপড়ের বদলানো লেখা (হিস্টোরি ও কপিসহ) */
fun clothEnglish(s: String): String = listOf(
    "কাপড়ের হিসাব" to "Cloth Calculator", "কাপড়" to "Cloth", "প্রতি গজ" to "per Goj", "মোট দাম" to "Total price",
    "মোট ইঞ্চি" to "Total inches", "মোট গিরা" to "Total Gira", "মোট" to "Total", "প্রায়" to "Approx.", "দাম" to "Price",
    "দর" to "Rate", "গজ" to "Goj", "গিরা" to "Gira", "ইঞ্চি" to "in", "ফুট" to "ft", "মিটার" to "m", "পিস" to "pcs", "নং" to "no."
).fold(s) { text, (bn, en) -> text.replace(bn, en) }

private fun load(s: String?): List<Tab> {
    val tabs = s?.split("#") ?: emptyList()
    return List(3) { k ->
        val parts = tabs.getOrNull(k)?.split(";") ?: return@List Tab()
        val rows = parts.drop(1).map { val f = it.split("|") + List(4) { "" }; Row4(f[0], f[1], f[2], f[3]) }
        Tab(rows.ifEmpty { listOf(Row4()) }, parts[0])
    }
}

private fun store(d: List<Tab>) = d.joinToString("#") { t -> t.rate + ";" + t.rows.joinToString(";") { "${it.a}|${it.b}|${it.p}|${it.q}" } }

private fun clean(s: String, dot: Boolean): String {
    val x = s.map { if (it in '০'..'৯') '0' + (it - '০') else it }.filter { it in '0'..'9' || (dot && it == '.') }.joinToString("")
    val k = x.indexOf('.')
    return (if (k < 0) x else x.substring(0, k + 1) + x.substring(k + 1).replace(".", "")).take(20)
}

/* চেহারা পুরোনো অ্যাপের CSS (.cfc .cfr .cfg .ares .cfa) থেকে; রং থিমের */
private fun soft(a: Float) = Theme.p.txt.copy(alpha = a)

private fun Modifier.topLine(): Modifier {
    val color = Theme.p.line
    return drawBehind { drawLine(color, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }
}

@Composable
private fun Field(label: String, v: String, modifier: Modifier, hint: String = "", dot: Boolean = true, wide: Boolean = false, focus: FocusRequester? = null, set: (String) -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, if (wide) Modifier else Modifier.fillMaxWidth(), color = soft(.88f), fontSize = if (wide) 15.sp else 13.5.sp,
            fontWeight = FontWeight.SemiBold, textAlign = if (wide) TextAlign.Start else TextAlign.Center, maxLines = 1)
        val shape = RoundedCornerShape(12.dp)
        BasicTextField(
            if (Lang.bnNum) Lang.ui(v) else v, { set(clean(it, dot)) },
            Modifier.fillMaxWidth().then(if (focus != null) Modifier.focusRequester(focus) else Modifier).height(46.dp).clip(shape).background(Theme.p.key).border(1.5.dp, soft(.32f), shape).padding(horizontal = 2.dp),
            textStyle = TextStyle(color = Theme.p.txt, fontSize = 16.sp, textAlign = TextAlign.Center),
            singleLine = true, cursorBrush = SolidColor(Theme.acc),
            keyboardOptions = KeyboardOptions(keyboardType = if (dot) KeyboardType.Decimal else KeyboardType.Number),
            decorationBox = { inner ->
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    if (v.isEmpty()) Text(hint, color = Theme.p.dim, fontSize = 16.sp)
                    inner()
                }
            }
        )
    }
}

@Composable
private fun Act(label: String, modifier: Modifier, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.clip(shape).background(if (down) Theme.acc else if (Theme.p.light) Theme.p.memory else Theme.p.key)
            .border(1.dp, if (Theme.p.light) Theme.p.line else Color.Transparent, shape)
            .clickable(source, null, onClick = onClick).padding(vertical = 12.dp),
        Alignment.Center
    ) { Text(label, color = if (down) Color.White else Theme.p.txt, fontSize = 16.sp) }
}

@Composable
fun ClothPage(onBack: () -> Unit, onSave: (HistItem) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tools", Context.MODE_PRIVATE) }
    var tab by remember { mutableStateOf(prefs.getInt("cltab", 2)) }
    var data by remember { mutableStateOf(load(prefs.getString("cl", null))) }
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(armed) { if (armed) { delay(3000); armed = false } }
    val d = data[tab]
    DisposableEffect(Unit) {
        Lang.pageEn = if (prefs.contains("sl_cl")) prefs.getBoolean("sl_cl", false) else null
        onDispose { Lang.pageEn = null }
    }
    val newRow = remember { FocusRequester() }
    var added by remember { mutableStateOf(0) }
    LaunchedEffect(added) { if (added > 0) runCatching { newRow.requestFocus() } }
    fun put(t: Tab) {
        data = data.toMutableList().also { it[tab] = t }
        prefs.edit().putString("cl", store(data)).apply()
    }
    fun toast(s: String) = Toast.makeText(context, Lang.ui(s), Toast.LENGTH_SHORT).show()
    val out = calc(tab, d)

    ToolPage("কাপড়ের হিসাব", onBack, pinned = {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(2 to "গজ-গিরা\n→ ইঞ্চি", 1 to "গিরা\n→ গজ-গিরা", 0 to "ইঞ্চি\n→ গজ-গিরা").forEach { (k, name) ->
                Box(
                    Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (tab == k) Theme.acc else Theme.p.key)
                        .clickable { tab = k; armed = false; prefs.edit().putInt("cltab", k).apply() }.padding(4.dp),
                    Alignment.Center
                ) { Text(name, color = if (tab == k) Color.White else Theme.p.txt, fontSize = 13.5.sp, textAlign = TextAlign.Center) }
            }
        }
    }, trailing = {
        Row(
            Modifier.height(24.dp).clip(RoundedCornerShape(8.dp)).background(Theme.p.key)
                .clickable { val v = !Lang.en; Lang.pageEn = v; prefs.edit().putBoolean("sl_cl", v).apply() }.padding(horizontal = 7.dp),
            Arrangement.spacedBy(3.dp), Alignment.CenterVertically
        ) {
            LineIcon("M3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0 M3 12h18 M12 3c3 3 3 15 0 18 M12 3c-3 3-3 15 0 18", Theme.p.txt, Modifier.size(11.dp))
            Text(if (Lang.en) "EN" else "বাং", color = Theme.p.txt, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Theme.p.memory).padding(14.dp), Arrangement.spacedBy(12.dp)) {
            Text(listOf("ইঞ্চি থেকে গজ-গিরা", "গিরা থেকে গজ-গিরা", "গজ-গিরা থেকে ইঞ্চি")[tab], color = Theme.p.txt, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(listOf("১ গজ = 36 ইঞ্চি = 16 গিরা\n১ গিরা = 2.25 ইঞ্চি", "১ গজ = 16 গিরা", "১ গজ = 36 ইঞ্চি\n১ গিরা = 2.25 ইঞ্চি")[tab], color = soft(.82f), fontSize = 14.sp)
            d.rows.forEachIndexed { i, row ->
                fun change(r: Row4) = put(d.copy(rows = d.rows.toMutableList().also { it[i] = r }))
                Column(Modifier.fillMaxWidth().border(1.dp, Theme.p.line, RoundedCornerShape(14.dp)).padding(10.dp), Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${i + 1} নং", color = soft(.85f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(out.rows[i].value, Modifier.weight(1f), color = Theme.acc, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
                    Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(Theme.p.key).border(1.dp, Theme.p.line, RoundedCornerShape(10.dp)).clickable {
                        put(d.copy(rows = if (d.rows.size > 1) d.rows.filterIndexed { j, _ -> j != i } else listOf(Row4())))
                    }, Alignment.Center) { LineIcon("M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3", Color(0xFFFF6B5E), Modifier.size(16.dp)) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Field(listOf("ইঞ্চি", "গিরা", "গজ")[tab], row.a, Modifier.weight(1.2f), focus = if (i == d.rows.lastIndex) newRow else null) { change(row.copy(a = it)) }
                    if (tab == 2) Field("গিরা", row.b, Modifier.weight(1f)) { change(row.copy(b = it)) }
                    Field("পিস", row.q, Modifier.weight(.8f), "1", false) { change(row.copy(q = it)) }
                    Field("দর (৳)", row.p, Modifier.weight(1.3f), if (pn(d.rate) > 0) d.rate else "") { change(row.copy(p = it)) }
                }
                if (out.rows[i].price.isNotEmpty()) Row(Modifier.fillMaxWidth().topLine().padding(top = 8.dp), Arrangement.spacedBy(10.dp)) {
                    Text(out.rows[i].priceLabel, Modifier.weight(1f), color = soft(.88f), fontSize = 15.sp)
                    Text(out.rows[i].price, color = Theme.acc, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                }
            }
            val accent = Theme.acc
            Box(Modifier.fillMaxWidth().height(42.dp).drawBehind {
                drawRoundRect(accent, cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))))
            }.clip(RoundedCornerShape(12.dp)).clickable {
                if (d.rows.size >= 60) toast("সর্বোচ্চ 60টি সারি") else { put(d.copy(rows = d.rows + Row4())); added++ }
            }, Alignment.Center) { Text("+ আরেকটা যোগ করুন", color = accent, fontSize = 15.sp) }
            Field("সব পিসের দর (৳/গজ)", d.rate, Modifier.fillMaxWidth(), wide = true) { put(d.copy(rate = it)) }
            Text("সারিতে আলাদা দর না দিলে এই দরটা ধরা হবে", color = soft(.82f), fontSize = 14.sp)
        }
        if (out.n > 0) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Theme.p.panel).padding(18.dp), Arrangement.spacedBy(6.dp)) {
            if (tab == 2) listOf(out.pair, out.big).forEach {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("মোট", Modifier.alignByBaseline(), color = soft(.88f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(it, Modifier.alignByBaseline(), color = Theme.acc, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                }
            } else Text(out.big, color = Theme.acc, fontSize = 24.sp, fontWeight = FontWeight.Medium)
            if (out.near.isNotEmpty()) Text(out.near, color = soft(.82f), fontSize = 14.sp)
            if (out.stat.isNotEmpty()) Text(out.stat, color = soft(.82f), fontSize = 14.sp, lineHeight = 22.sp)
            if (out.price.isNotEmpty()) Row(Modifier.fillMaxWidth().topLine().padding(vertical = 12.dp), Arrangement.spacedBy(12.dp)) {
                Text("মোট দাম", Modifier.weight(1f), color = Theme.p.txt, fontSize = 17.sp)
                Text(out.price, color = Theme.p.txt, fontSize = 17.sp)
            }
            val text = out.text.joinToString("\n") { Lang.ui(it) }
            Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(10.dp)) {
                Act("কপি", Modifier.weight(1f)) {
                    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("result", text))
                    toast("কপি হয়েছে")
                }
                Act("শেয়ার", Modifier.weight(1f)) {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                    context.startActivity(Intent.createChooser(send, null))
                }
                Act("সেভ", Modifier.weight(1f)) {
                    onSave(HistItem(System.currentTimeMillis(), out.he, out.hr, "", "", out.hx, out.hu))
                    toast("আগের হিসাবে সেভ হয়েছে")
                }
            }
        }
        ClearButton("এই হিসাব মুছুন", "নিশ্চিত? আবার চাপুন", armed) {
            if (armed) put(Tab())
            armed = !armed
        }
    }
}
