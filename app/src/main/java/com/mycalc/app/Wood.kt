package com.mycalc.app

import android.content.*
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.coroutines.delay

// সারির ঘর: দৈর্ঘ্য, প্রস্থ বা বেড়, পুরুত্ব, পিস, দর
private val BLANK = listOf("", "", "", "", "")
private fun wnum(s: String) = s.toDoubleOrNull() ?: Double.NaN
private fun pieces(s: String) = if (s.isEmpty()) 1.0 else wnum(s)
private fun round2(x: Double) = BigDecimal(Math.floor(x * 100 + .5) / 100).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

/** পুরোনো অ্যাপের cfRowC ও cfRowR */
private fun cft(s: Int, r: List<String>, hat: Boolean, bad: String): Double? {
    val l = wnum(r[0]) * if (hat) 1.5 else 1.0
    val n = pieces(r[3])
    if (s == 0) {
        val w = wnum(r[1]); val t = wnum(r[2])
        return if (l > 0 && w > 0 && t > 0 && n > 0) l * w * t / 144 * n else null
    }
    val b = wnum(bad)
    val g = wnum(r[1]) - if (b.isNaN()) 0.0 else b
    if (!(l > 0 && g > 0 && n > 0)) return null
    val q = g / 4
    return q * q * l / 144 * n
}

fun woodEnglish(s: String): String = listOf(
    "কাঠের হিসাব (CFT)" to "Wood Calculator (CFT)", "চিরাই কাঠ (CFT হিসাব)" to "Sawn wood (CFT)",
    "দৈর্ঘ্য × প্রস্থ × পুরুত্ব ÷ 144" to "Length × Width × Thickness ÷ 144", "(বেড় ÷ 4)² × দৈর্ঘ্য ÷ 144" to "(Girth ÷ 4)² × Length ÷ 144",
    "দৈর্ঘ্য ফুট বা হাতে (১ হাত = ১.৫ ফুট)" to "Length in ft or Hat (1 Hat = 1.5 ft)",
    "সব সারির দর" to "Rate for all rows", "চিরাই কাঠ" to "Sawn wood", "গোল কাঠ" to "Round wood", "চিরাই" to "Sawn", "গোল" to "Round",
    "দৈর্ঘ্য" to "Length", "প্রস্থ" to "Width", "পুরুত্ব" to "Thickness", "বেড়" to "Girth", "ছাল বাদ" to "Bark less",
    "ঘনমিটার" to "Cubic metre", "প্রতি" to "per", "মোট দাম" to "Total price", "মোট" to "Total", "দাম" to "Price", "দর" to "Rate",
    "ইঞ্চি" to "in", "ফুট" to "ft", "হাত" to "Hat", "পিস" to "pcs"
).fold(s) { text, (bn, en) -> text.replace(bn, en) }

@Composable
fun WoodPage(onBack: () -> Unit, onSave: (HistItem) -> Unit) {
    val tapCtx = androidx.compose.ui.platform.LocalContext.current
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tools", Context.MODE_PRIVATE) }
    var tab by remember { mutableStateOf(prefs.getInt("wdtab", 0)) }
    // head: cu, ru, cr, rr, bad
    var head by remember { mutableStateOf((prefs.getString("wdh", null) ?: "ft;ft;;;").split(";")) }
    fun load(k: Int) = prefs.getString("wd$k", null)?.split(";")?.map { it.split("|") + BLANK }?.map { it.take(5) } ?: listOf(BLANK)
    var data by remember { mutableStateOf(listOf(load(0), load(1))) }
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(armed) { if (armed) { delay(3000); armed = false } }
    fun setHead(i: Int, v: String) {
        head = head.toMutableList().also { it[i] = v }
        prefs.edit().putString("wdh", head.joinToString(";")).apply()
    }
    fun setRows(k: Int, rows: List<List<String>>) {
        data = data.toMutableList().also { it[k] = rows }
        prefs.edit().putString("wd$k", rows.joinToString(";") { it.joinToString("|") }).apply()
    }
    fun toast(s: String) = Toast.makeText(context, Lang.ui(s), Toast.LENGTH_SHORT).show()

    val newRow = remember { androidx.compose.ui.focus.FocusRequester() }
    var added by remember { mutableStateOf(0) }
    LaunchedEffect(added) { if (added > 0) runCatching { newRow.requestFocus() } }

    val names = listOf("চিরাই কাঠ", "গোল কাঠ")
    val sum = DoubleArray(2); val cost = DoubleArray(2); val count = IntArray(2)
    val values = List(2) { mutableListOf<Double?>() }
    val rates = List(2) { mutableListOf<Double>() }
    val detail = mutableListOf<String>()
    for (s in 0..1) {
        val unit = if (head[s] == "hat") "হাত" else "ফুট"
        val general = wnum(head[2 + s])
        val lines = mutableListOf<String>()
        data[s].forEach { r ->
            val x = cft(s, r, head[s] == "hat", head[4])
            val own = wnum(r[4])
            val rate = if (x == null) 0.0 else if (own > 0) own else if (general > 0) general else 0.0
            values[s].add(x); rates[s].add(rate)
            if (x != null) {
                sum[s] += x; count[s]++; cost[s] += x * rate
                val size = if (s == 0) "${r[1]} ইঞ্চি × ${r[2]} ইঞ্চি" else "${r[1]} ইঞ্চি বেড়"
                lines += "${count[s]}) ${r[0]} $unit × $size × ${r[3].ifEmpty { "1" }} পিস = ${cf(x, 2)} CFT" +
                    if (rate > 0) ", দর ৳ ${cf(rate, 2)} = ৳ ${cf(x * rate, 2)}" else ""
            }
        }
        if (count[s] > 0) {
            detail += ""; detail += "${names[s]}:"; detail += lines
            if (s == 1 && wnum(head[4]) > 0) detail += "(ছাল বাদ ${head[4]} ইঞ্চি)"
        }
    }
    val total = sum[0] + sum[1]
    val price = cost[0] + cost[1]

    PageLanguage(prefs, "sl_tm")
    ToolPage("কাঠের হিসাব (CFT)", onBack, pinned = {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            names.forEachIndexed { k, name ->
                val color = if (tab == k) Color.White else Theme.p.txt
                Column(
                    Modifier.weight(1f).heightIn(min = 54.dp).clip(RoundedCornerShape(12.dp)).background(if (tab == k) Theme.acc else Theme.p.key)
                        .clickable { Feedback.tap(tapCtx); tab = k; armed = false; prefs.edit().putInt("wdtab", k).apply() }.padding(4.dp),
                    Arrangement.Center, Alignment.CenterHorizontally
                ) {
                    Text(name, color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    if (count[k] > 0) Text("${cf(sum[k], 2)} CFT", color = color.copy(alpha = .85f), fontSize = 12.sp)
                }
            }
        }
    }, trailing = { LangPill(prefs, "sl_tm") }) {
        val s = tab
        val soft = Theme.p.txt.copy(alpha = .82f)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Theme.p.memory).padding(14.dp), Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(names[s], Modifier.weight(1f), color = Theme.p.txt, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                listOf("ft" to "ফুট", "hat" to "হাত").forEach { (id, name) ->
                    val on = head[s] == id
                    Box(Modifier.height(32.dp).clip(RoundedCornerShape(10.dp)).background(if (on) Theme.acc else Theme.p.key)
                        .clickable { setHead(s, id) }.padding(horizontal = 14.dp), Alignment.Center) {
                        Text(name, color = if (on) Color.White else Theme.p.txt, fontSize = 14.sp)
                    }
                }
            }
            Column {
                Text(if (s == 0) "দৈর্ঘ্য × প্রস্থ × পুরুত্ব ÷ 144" else "(বেড় ÷ 4)² × দৈর্ঘ্য ÷ 144", color = soft, fontSize = 14.sp)
                Text("দৈর্ঘ্য ফুট বা হাতে (১ হাত = ১.৫ ফুট)", color = soft, fontSize = 14.sp)
            }
            val length = if (head[s] == "hat") "দৈর্ঘ্য (হাত)" else "দৈর্ঘ্য (ফুট)"
            data[s].forEachIndexed { i, r ->
                fun set(j: Int, v: String) = setRows(s, data[s].toMutableList().also { rows -> rows[i] = r.toMutableList().also { it[j] = v } })
                val x = values[s][i]
                Column(Modifier.fillMaxWidth().border(1.dp, Theme.p.line, RoundedCornerShape(14.dp)).padding(10.dp), Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("${i + 1} নং", color = soft, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(if (x == null) "" else "= ${cf(x, 2)} CFT", Modifier.weight(1f), color = Theme.acc, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
                        Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(Theme.p.key).border(1.dp, Theme.p.line, RoundedCornerShape(10.dp))
                            .clickable { setRows(s, if (data[s].size > 1) data[s].filterIndexed { j, _ -> j != i } else listOf(BLANK)) }, Alignment.Center) {
                            LineIcon("M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3", Color(0xFFFF6B5E), Modifier.size(16.dp))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                        Field(length, r[0], Modifier.weight(1.1f), focus = if (i == data[s].lastIndex) newRow else null) { set(0, it) }
                        Field(if (s == 0) "প্রস্থ (ইঞ্চি)" else "বেড় (ইঞ্চি)", r[1], Modifier.weight(1f)) { set(1, it) }
                        if (s == 0) Field("পুরুত্ব (ইঞ্চি)", r[2], Modifier.weight(1f)) { set(2, it) }
                        Field("পিস", r[3], Modifier.weight(.8f), "1", false) { set(3, it) }
                    }
                    Field("দর (৳/CFT)", r[4], Modifier.fillMaxWidth(), if (wnum(head[2 + s]) > 0) head[2 + s] else "", wide = true) { set(4, it) }
                    val rate = rates[s][i]
                    if (x != null && rate > 0) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("দাম (৳ ${cf(rate, 2)} প্রতি CFT)", Modifier.weight(1f), color = soft, fontSize = 15.sp)
                        Text("৳ ${cf(x * rate, 2)}", color = Theme.acc, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            val accent = Theme.acc
            Box(Modifier.fillMaxWidth().height(42.dp).drawBehind {
                drawRoundRect(accent, cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))))
            }.clip(RoundedCornerShape(12.dp)).clickable {
                if (data[s].size >= 60) toast("সর্বোচ্চ 60টি সারি") else { setRows(s, data[s] + listOf(BLANK)); added++ }
            }, Alignment.Center) { Text("+ আরেকটা যোগ করুন", color = accent, fontSize = 15.sp) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                if (s == 1) Field("ছাল বাদ (ইঞ্চি)", head[4], Modifier.weight(1f), wide = true) { setHead(4, it) }
                Field("সব সারির দর (৳/CFT)", head[2 + s], Modifier.weight(1f), wide = true) { setHead(2 + s, it) }
            }
            Text("সারিতে আলাদা দর না দিলে এই দরটা ধরা হবে", color = soft, fontSize = 14.sp)
            if (count[s] > 0) Row {
                Text("মোট", Modifier.weight(1f), color = Theme.p.txt, fontSize = 16.sp)
                Text("${cf(sum[s], 2)} CFT" + if (cost[s] > 0) " • ৳ ${cf(cost[s], 2)}" else "", color = Theme.acc, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (count[0] + count[1] > 0) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Theme.p.panel).padding(18.dp)) {
            Text("${cf(total, 2)} CFT", Modifier.padding(bottom = 12.dp), color = Theme.acc, fontSize = 24.sp, fontWeight = FontWeight.Medium)
            val rows = listOfNotNull(
                "ঘনমিটার" to cf(total * 0.0283168, 3),
                if (count[0] > 0) names[0] to "${cf(sum[0], 2)} CFT" else null,
                if (count[1] > 0) names[1] to "${cf(sum[1], 2)} CFT" else null,
                if (price > 0) "মোট দাম" to "৳ ${cf(price, 2)}" else null
            )
            rows.forEach { (label, value) ->
                Box(Modifier.fillMaxWidth().height(1.dp).background(Theme.p.line))
                Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(label, Modifier.weight(1f), color = Theme.p.txt, fontSize = 17.sp)
                    Text(value, color = Theme.p.txt, fontSize = 17.sp)
                }
            }
            val out = listOf("কাঠের হিসাব (CFT)") + detail + "" + "মোট: ${cf(total, 2)} CFT" +
                listOfNotNull(if (price > 0) "মোট দাম: ৳ ${cf(price, 2)}" else null)
            val text = out.joinToString("\n") { Lang.ui(it) }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Act("কপি", Modifier.weight(1f)) {
                    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("result", text))
                    toast("কপি হয়েছে")
                }
                Act("শেয়ার", Modifier.weight(1f)) {
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
                }
                Act("সেভ", Modifier.weight(1f)) {
                    val parts = listOfNotNull(if (count[0] > 0) "চিরাই ${round2(sum[0])}" else null, if (count[1] > 0) "গোল ${round2(sum[1])}" else null)
                    onSave(HistItem(System.currentTimeMillis(), parts.joinToString("+") + " CFT", round2(total), "", ""))
                    toast("আগের হিসাবে সেভ হয়েছে")
                }
            }
        }
        ClearButton("সব মুছুন", "নিশ্চিত? আবার চাপুন", armed) {
            if (armed) {
                setRows(0, listOf(BLANK)); setRows(1, listOf(BLANK))
                setHead(2, ""); setHead(3, ""); setHead(4, "")
            }
            armed = !armed
        }
    }
}
