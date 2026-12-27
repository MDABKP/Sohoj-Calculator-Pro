package com.mycalc.app

import android.content.*
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.*
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.*

private val MONTHS = listOf("জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর")
private val DAYS = listOf("রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার")

private data class Day(val y: Int, val m: Int, val d: Int) {
    private fun cal() = GregorianCalendar(TimeZone.getTimeZone("UTC")).apply { clear(); set(y, m - 1, d) }
    val n get() = cal().timeInMillis / 86_400_000L
    val week get() = DAYS[cal().get(Calendar.DAY_OF_WEEK) - 1]
    fun length() = cal().getActualMaximum(Calendar.DAY_OF_MONTH)
    fun addMonths(k: Int): Day {
        val t = m - 1 + k
        val first = Day(y + t.floorDiv(12), t.mod(12) + 1, 1)
        return first.copy(d = minOf(d, first.length()))
    }
}

private fun today() = Calendar.getInstance().let { Day(it.get(Calendar.YEAR), it.get(Calendar.MONTH) + 1, it.get(Calendar.DAY_OF_MONTH)) }

/** দিন, মাস, সাল (০ মানে বাছা হয়নি) থেকে ঠিক তারিখ */
private fun day(p: List<Int>): Day? =
    if (p.any { it == 0 } || p[0] > Day(p[2], p[1], 1).length()) null else Day(p[2], p[1], p[0])

private fun ageRows(a: Day, b: Day): List<Pair<String, String>> {
    var mo = (b.y - a.y) * 12 + (b.m - a.m)
    while (a.addMonths(mo).n > b.n) mo--
    while (a.addMonths(mo + 1).n <= b.n) mo++
    val days = b.n - a.n
    var year = b.y
    fun birthday() = Day(year, a.m, 1).let { it.copy(d = minOf(a.d, it.length())) }
    if (birthday().n < b.n) year++
    val left = birthday().n - b.n
    return listOf(
        "বয়স" to "${mo / 12} বছর ${mo % 12} মাস ${b.n - a.addMonths(mo).n} দিন",
        "মোট মাস" to fmtNum("$mo"),
        "মোট সপ্তাহ" to "${fmtNum("${days / 7}")} সপ্তাহ ${days % 7} দিন",
        "মোট দিন" to fmtNum("$days"),
        "মোট ঘণ্টা" to fmtNum("${days * 24}"),
        "জন্মবার" to a.week,
        "পরের জন্মদিন" to if (left == 0L) "আজই! 🎉 (${year - a.y} বছর পূর্ণ)"
        else "$left দিন বাকি (${birthday().week}, ${year - a.y} বছর পূর্ণ হবে)"
    )
}

private fun num(s: String): Double? = s.map { if (it in '০'..'৯') '0' + (it - '০') else it }
    .joinToString("").toDoubleOrNull()

private fun f(x: Double, places: Int): String {
    val s = BigDecimal(x).setScale(places, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    return fmtNum(if (x == 0.0) "0" else s).replace("-", "−")
}

/** শতকরার তিন ধরন: উত্তর ও ধাপ, অথবা ভুলের বার্তা */
private fun percent(tab: Int, v: List<String>): List<Pair<String, String>>? {
    val n = v.take(if (tab == 0) 3 else 2).map { num(it) ?: return null }
    if (n.any { it > 1e12 }) return listOf("ভুল" to "সংখ্যাটি অনেক বড়")
    val a = n[0]
    val b = n[1]
    return when (tab) {
        0 -> if (a == 0.0) listOf("ভুল" to "মোট সংখ্যা ০ হলে হিসাব করা যায় না") else {
            val r = b * n[2] / a
            listOf("উত্তর" to f(r, 2) + (if (n[2] == 100.0) "%" else ""), "ধাপ" to "${f(b, 4)} × ${f(n[2], 4)} ÷ ${f(a, 4)} = ${f(r, 2)}")
        }
        1 -> if (a == 0.0) listOf("ভুল" to "আগের সংখ্যা ০ হলে হার বের করা যায় না") else {
            val d = b - a
            val r = Math.abs(d * 100 / a)
            listOf(
                "উত্তর" to if (d == 0.0) "কোনো পরিবর্তন নেই" else "${f(r, 2)}% ${if (d > 0) "বৃদ্ধি" else "হ্রাস"}",
                "ধাপ" to "(${f(b, 4)} − ${f(a, 4)}) × 100 ÷ ${f(a, 4)} = ${if (d < 0) "−" else ""}${f(r, 2)}"
            )
        }
        else -> if (b == 0.0) listOf("ভুল" to "শতাংশ ০ হলে মূল সংখ্যা বের করা যায় না") else
            listOf("উত্তর" to f(a * 100 / b, 2), "ধাপ" to "${f(a, 4)} × 100 ÷ ${f(b, 4)} = ${f(a * 100 / b, 2)}")
    }
}

@Composable
private fun ToolPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    BackHandler(onBack = onBack)
    Column(
        Modifier.fillMaxSize().background(Theme.p.bg)
            .clickable(remember { MutableInteractionSource() }, null) {}
            .verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Chip("←", false, onBack)
            Text(title, Modifier.padding(start = 12.dp), color = Theme.p.txt, fontSize = 20.sp)
        }
        content()
    }
}

@Composable
private fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(12.dp)).background(if (on) Theme.acc else Theme.p.key)
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp)
    ) { Text(label, color = if (on) Color.White else Theme.p.txt, fontSize = 15.sp) }
}

@Composable
private fun Pick(label: String, options: List<Pair<Int, String>>, set: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Chip(label, false) { open = true }
        DropdownMenu(open, { open = false }, Modifier.background(Theme.p.key).heightIn(max = 300.dp)) {
            options.forEach { (value, name) ->
                DropdownMenuItem(text = { Text(name, color = Theme.p.txt) }, onClick = { open = false; set(value) })
            }
        }
    }
}

@Composable
private fun DateRow(p: List<Int>, set: (List<Int>) -> Unit) {
    fun at(i: Int, v: Int) = set(p.toMutableList().also { it[i] = v })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pick(if (p[0] == 0) "দিন" else "${p[0]}", (1..31).map { it to "$it" }) { at(0, it) }
        Pick(if (p[1] == 0) "মাস" else MONTHS[p[1] - 1], MONTHS.mapIndexed { i, m -> i + 1 to m }) { at(1, it) }
        Pick(if (p[2] == 0) "সাল" else "${p[2]}", (today().y + 10 downTo 1900).map { it to "$it" }) { at(2, it) }
    }
}

/** ফলাফলের কার্ড, কপি ও শেয়ারসহ */
@Composable
private fun Result(head: String, rows: List<Pair<String, String>>) {
    val context = LocalContext.current
    val text = Lang.ui(head) + "\n" + rows.joinToString("\n") { "${Lang.ui(it.first)}: ${Lang.ui(it.second)}" }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Theme.p.panel).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEachIndexed { i, r ->
            Text(r.first, color = Theme.p.dim, fontSize = 12.sp)
            Text(r.second, color = Theme.p.txt, fontSize = if (i == 0) 24.sp else 16.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("কপি", false) {
                (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                    .setPrimaryClip(ClipData.newPlainText("result", text))
                Toast.makeText(context, Lang.ui("কপি হয়েছে"), Toast.LENGTH_SHORT).show()
            }
            Chip("শেয়ার", false) {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                context.startActivity(Intent.createChooser(send, null))
            }
        }
    }
}

@Composable
fun AgePage(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tools", Context.MODE_PRIVATE) }
    var birth by remember {
        mutableStateOf(prefs.getString("birth", null)?.split("-")?.map { it.toInt() } ?: listOf(0, 0, 0))
    }
    var until by remember { mutableStateOf(today().let { listOf(it.d, it.m, it.y) }) }
    ToolPage("বয়সের ক্যালকুলেটর", onBack) {
        Text("জন্মতারিখ", color = Theme.p.dim, fontSize = 14.sp)
        DateRow(birth) { birth = it; prefs.edit().putString("birth", it.joinToString("-")).apply() }
        Text("কোন তারিখ পর্যন্ত", color = Theme.p.dim, fontSize = 14.sp)
        DateRow(until) { until = it }
        Chip("আজকের তারিখ", false) { until = today().let { listOf(it.d, it.m, it.y) } }
        val a = day(birth)
        val b = day(until)
        if (a == null || b == null) Text("দুটো তারিখই ঠিকভাবে দিন", color = Theme.p.dim, fontSize = 14.sp)
        else if (a.n > b.n) Text("জন্মতারিখ শেষ তারিখের আগে হতে হবে", color = Color(0xFFFF6B5E), fontSize = 14.sp)
        else Result("বয়সের হিসাব", ageRows(a, b))
        Chip("মুছুন", false) { birth = listOf(0, 0, 0); prefs.edit().remove("birth").apply() }
    }
}

@Composable
fun PercentPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tools", Context.MODE_PRIVATE) }
    var tab by remember { mutableStateOf(prefs.getInt("tab", 0)) }
    fun read(t: Int) = (prefs.getString("pc$t", null) ?: if (t == 0) "||100" else "||").split("|")
    var v by remember(tab) { mutableStateOf(read(tab)) }
    val labels = listOf(listOf("মোট সংখ্যা", "অংশ", "কত-তে"), listOf("আগের সংখ্যা", "পরের সংখ্যা"), listOf("অংশ", "শতাংশ %"))
    ToolPage("শতকরা হিসাব", onBack) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("শতকরা কত", "বাড়া-কমা", "মূল সংখ্যা").forEachIndexed { i, name ->
                Chip(name, tab == i) { tab = i; prefs.edit().putInt("tab", i).apply() }
            }
        }
        labels[tab].forEachIndexed { i, label ->
            OutlinedTextField(
                v.getOrElse(i) { "" },
                { s ->
                    v = v.toMutableList().also { it[i] = s.filter { c -> c.isDigit() || c == '.' }.take(20) }
                    prefs.edit().putString("pc$tab", v.joinToString("|")).apply()
                },
                Modifier.fillMaxWidth(), label = { Text(label, color = Theme.p.dim, fontSize = 13.sp) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Theme.p.txt, unfocusedTextColor = Theme.p.txt, focusedBorderColor = Theme.acc)
            )
        }
        percent(tab, v)?.let { Result("শতকরা হিসাব", it) }
        Chip("মুছুন", false) {
            prefs.edit().remove("pc$tab").apply()
            v = read(tab)
        }
    }
}
