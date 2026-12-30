package com.mycalc.app

import android.content.*
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.delay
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

private class Pc(val big: String = "—", val rows: List<Pair<String, String>> = emptyList(), val steps: String = "", val ans: String = "", val error: String = "", val value: String = "")

/** পুরোনো অ্যাপের pcCalc() হুবহু */
private fun percent(t: Int, v: List<String>): Pc {
    val need = if (t == 0) 3 else 2
    val n = List(need) { num(v.getOrElse(it) { "" }) ?: return Pc() }
    if (n.any { it > 1e12 }) return Pc(error = "সংখ্যাটি অনেক বড়")
    fun c(x: Double, d: Int = 4) = cf(x, d)
    fun raw(x: Double) = cf(x, 2).replace(",", "")
    if (t == 0) {
        if (n[0] == 0.0) return Pc(error = "মোট সংখ্যা ০ হলে হিসাব করা যায় না")
        val r = n[1] * n[2] / n[0]
        val steps = "${c(n[1])} × ${c(n[2])} ÷ ${c(n[0])} = ${c(r, 2)}"
        val ans = if (n[2] != 100.0) "${c(n[0])}-তে ${c(n[1])} হলে ${c(n[2])}-তে ${c(r, 2)} হয়" else ""
        val rows = (if (ans.isEmpty()) emptyList() else listOf("মানে" to ans)) + ("ধাপ" to steps)
        return Pc(c(r, 2) + if (n[2] == 100.0) "%" else "", rows, steps, ans, value = raw(r))
    }
    if (t == 1) {
        if (n[0] == 0.0) return Pc(error = "আগের সংখ্যা ০ হলে হার বের করা যায় না")
        val d = n[1] - n[0]
        val r = Math.abs(d * 100 / n[0])
        val big = if (d == 0.0) "কোনো পরিবর্তন নেই" else "${c(r, 2)}% ${if (d > 0) "বৃদ্ধি" else "হ্রাস"}"
        val steps = "(${c(n[1])} − ${c(n[0])}) × 100 ÷ ${c(n[0])} = ${if (d < 0) "−" else ""}${c(r, 2)}"
        val rows = (if (d == 0.0) emptyList() else listOf("ফারাক" to (if (d > 0) "+" else "−") + c(Math.abs(d)))) + ("ধাপ" to steps)
        return Pc(big, rows, steps, value = raw(r))
    }
    if (n[1] == 0.0) return Pc(error = "শতাংশ ০ হলে মূল সংখ্যা বের করা যায় না")
    val r = n[0] * 100 / n[1]
    val steps = "${c(n[0])} × 100 ÷ ${c(n[1])} = ${c(r, 2)}"
    return Pc(c(r, 2), listOf("ধাপ" to steps), steps, value = raw(r))
}

/** প্রশ্নের বাক্য: {0} {1} {2} জায়গায় সংখ্যা বসে */
private fun sentence(t: Int) = if (Lang.en) listOf("If {1} out of {0}, how much out of {2}?", "From {0} to {1}: what is the percent change?", "{0} is {1}% of a number. What is the number?")[t]
else listOf("{0}-তে {1} হলে {2}-তে কত হয়?", "{0} থেকে {1} হলে শতকরা কত বাড়ল বা কমল?", "{0} হলো একটা সংখ্যার {1}%, সংখ্যাটা কত?")[t]

private val SLOT = Regex("\\{(\\d)\\}")

@Composable
internal fun ToolPage(
    title: String, onBack: () -> Unit,
    pinned: @Composable ColumnScope.() -> Unit = {},
    trailing: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    DisposableEffect(Unit) { onDispose { focus.clearFocus(force = true) } }
    BackHandler(onBack = onBack)
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().background(Theme.p.bg).clickable(remember { MutableInteractionSource() }, null) {}.imePadding()) {
        // হেডার (ও ট্যাব) ওপরে আটকে থাকে, পুরোনো অ্যাপের মতো
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 4.dp), Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Theme.p.key).clickable(onClick = onBack), Alignment.Center) {
                    LineIcon("M15 5l-7 7 7 7", Theme.p.txt, Modifier.size(26.dp))
                }
                Text(title, Modifier.weight(1f).padding(start = 10.dp), color = Theme.p.txt, fontSize = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                trailing()
            }
            pinned()
        }
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) { content() }
    }
    PickSheet.Host()
    }
}

@Composable
internal fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(12.dp)).background(if (on) Theme.acc else Theme.p.key)
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp)
    ) { Text(label, color = if (on) Color.White else Theme.p.txt, fontSize = 15.sp) }
}

@Composable
private fun Pick(title: String, empty: String, value: Int, shown: String, options: List<Pair<Int, String>>, modifier: Modifier, lit: Boolean, scrollTo: Int, set: (Int) -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier.height(48.dp).clip(shape).background(Theme.p.key)
            .border(1.5.dp, if (lit) Theme.acc else Theme.p.txt.copy(alpha = .32f), shape)
            .clickable { PickSheet.request = PickRequest(title, listOf(0 to empty) + options, value, scrollTo, true, set) }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(if (value == 0) empty else shown, Modifier.weight(1f), color = Theme.p.txt, fontSize = 18.sp, maxLines = 1)
        LineIcon("M6 9l6 6 6-6", Theme.p.dim, Modifier.size(14.dp))
    }
}

@Composable
private fun DateRow(p: List<Int>, lit: Boolean = false, set: (List<Int>) -> Unit) {
    fun at(i: Int, v: Int) = set(p.toMutableList().also { it[i] = v })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        fun two(v: Int) = "$v".padStart(2, '0')
        Pick("দিন বাছুন", "দিন", p[0], two(p[0]), (1..31).map { it to two(it) }, Modifier.weight(.26f), lit, p[0]) { at(0, it) }
        Pick("মাস বাছুন", "মাস", p[1], MONTHS.getOrElse(p[1] - 1) { "" }, MONTHS.mapIndexed { i, m -> i + 1 to m }, Modifier.weight(.47f), lit, p[1]) { at(1, it) }
        Pick("সাল বাছুন", "সাল", p[2], "${p[2]}", (today().y + 10 downTo 1900).map { it to "$it" }, Modifier.weight(.27f), lit, if (p[2] == 0) today().y else p[2]) { at(2, it) }
    }
}

@Composable
internal fun ClearButton(label: String, armedLabel: String, armed: Boolean, onClick: () -> Unit) {
    val red = Color(0xFFEF4D3A)
    Box(Modifier.fillMaxWidth().padding(top = 8.dp), Alignment.Center) {
        Box(
            Modifier.heightIn(min = 36.dp).clip(RoundedCornerShape(12.dp)).background(if (armed) Color(0xFFE8432E) else Color.Transparent)
                .border(1.5.dp, red, RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 6.dp),
            Alignment.Center
        ) { Text(if (armed) armedLabel else label, color = if (armed) Color.White else red, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
private fun Btn(label: String, modifier: Modifier, accent: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(14.dp)).background(if (accent) Theme.acc else Theme.p.key).clickable(onClick = onClick).padding(vertical = 12.dp),
        Alignment.Center
    ) { Text(label, color = if (accent) Color.White else Theme.p.txt, fontSize = 17.sp) }
}

private fun copyText(context: Context, text: String) {
    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("result", text))
    Toast.makeText(context, Lang.ui("কপি হয়েছে"), Toast.LENGTH_SHORT).show()
}

private fun shareText(context: Context, text: String) =
    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))

private fun today3() = today().let { listOf(it.d, it.m, it.y) }

@Composable
fun AgePage(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tools", Context.MODE_PRIVATE) }
    var birth by remember { mutableStateOf(prefs.getString("birth", null)?.split("-")?.map { it.toInt() } ?: listOf(0, 0, 0)) }
    var until by remember { mutableStateOf(today3()) }
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(armed) { if (armed) { delay(3000); armed = false } }
    var flash by remember { mutableStateOf(0) }
    var lit by remember { mutableStateOf(false) }
    LaunchedEffect(flash) { if (flash > 0) { lit = true; delay(700); lit = false } }
    val soft = Theme.p.txt.copy(alpha = .85f)
    PageLanguage(prefs, "sl_age")
    ToolPage("বয়সের ক্যালকুলেটর", onBack, trailing = { LangPill(prefs, "sl_age") }) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("জন্মতারিখ", color = soft, fontSize = 15.sp)
            DateRow(birth) { birth = it; prefs.edit().putString("birth", it.joinToString("-")).apply() }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Theme.p.line))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("কোন তারিখ পর্যন্ত", Modifier.weight(1f), color = soft, fontSize = 15.sp)
                Row(
                    Modifier.height(26.dp).clip(RoundedCornerShape(13.dp)).background(Theme.p.key)
                        .clickable { until = today3(); flash++ }.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LineIcon("M3 8a3 3 0 0 1 3-3h12a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3h-12a3 3 0 0 1-3-3z M3 10h18 M8 3v4 M16 3v4", Theme.acc, Modifier.size(14.dp))
                    Text("আজকের তারিখ", Modifier.padding(start = 5.dp), color = Theme.acc, fontSize = 14.sp, maxLines = 1)
                }
            }
            DateRow(until, lit) { until = it }
        }
        ClearButton("মুছুন", "আবার চাপুন", armed) {
            if (armed) { birth = listOf(0, 0, 0); until = listOf(0, 0, 0); prefs.edit().remove("birth").apply() }
            armed = !armed
        }
        val a = day(birth)
        val b = day(until)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Theme.p.panel).padding(18.dp)) {
            if (a == null || b == null) Text("দুটো তারিখই ঠিকভাবে দিন (দিন, মাস ও 4 অঙ্কের সাল)", color = Theme.acc, fontSize = 16.sp)
            else if (a.n > b.n) Text("জন্মতারিখ শেষ তারিখের আগে হতে হবে", color = Theme.acc, fontSize = 16.sp)
            else {
                val rows = ageRows(a, b)
                Text(rows[0].second, Modifier.padding(bottom = 8.dp), color = Theme.p.txt, fontSize = 28.sp, fontWeight = FontWeight.Medium, lineHeight = 35.sp)
                rows.drop(1).forEach { Line(it.first, it.second) }
                fun date(p: List<Int>) = "${p[0].toString().padStart(2, '0')} ${Lang.ui(MONTHS[p[1] - 1])} ${p[2]}"
                val text = (listOf(Lang.ui("জন্মতারিখ") + ": " + Lang.ui(date(birth)), Lang.ui("হিসাব করা তারিখ") + ": " + Lang.ui(date(until)), Lang.ui(rows[0].second)) +
                    rows.drop(1).map { "${Lang.ui(it.first)}: ${Lang.ui(it.second)}" }).joinToString("\n")
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Btn("কপি", Modifier.weight(1f)) { copyText(context, text) }
                    Btn("শেয়ার", Modifier.weight(1f), true) { shareText(context, text) }
                }
            }
        }
    }
}

@Composable
private fun Line(label: String, value: String) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Theme.p.line))
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, color = Theme.p.dim, fontSize = 17.sp)
        Text(value, Modifier.weight(1f), color = Theme.p.txt, fontSize = 17.sp, textAlign = TextAlign.End)
    }
}

@Composable
fun PercentPage(onBack: () -> Unit, onSave: (HistItem) -> Unit) {
    val tapCtx = androidx.compose.ui.platform.LocalContext.current
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tools", Context.MODE_PRIVATE) }
    var tab by remember { mutableStateOf(prefs.getInt("tab", 0)) }
    fun read(t: Int) = (prefs.getString("pc$t", null) ?: if (t == 0) "||100" else "||").split("|")
    var v by remember(tab) { mutableStateOf(read(tab)) }
    val labels = listOf(listOf("মোট সংখ্যা", "অংশ", "কত-তে"), listOf("আগের সংখ্যা", "পরের সংখ্যা"), listOf("অংশ", "শতাংশ %"))[tab]
    PageLanguage(prefs, "sl_pcp")
    ToolPage("শতকরা হিসাব", onBack, pinned = {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("শতকরা\nকত", "বাড়া-কমার\nহার", "মূল\nসংখ্যা").forEachIndexed { i, name ->
                Box(
                    Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(12.dp)).background(if (tab == i) Theme.acc else Theme.p.key)
                        .clickable { Feedback.tap(tapCtx); tab = i; prefs.edit().putInt("tab", i).apply() }.padding(4.dp),
                    Alignment.Center
                ) { Text(name, color = if (tab == i) Color.White else Theme.p.txt, fontSize = 13.5.sp, textAlign = TextAlign.Center) }
            }
        }
    }, trailing = { LangPill(prefs, "sl_pcp") }) {
        val shown = labels.indices.map { num(v.getOrElse(it) { "" })?.let { n -> cf(n, 4) } }
        val template = sentence(tab)
        val rich = buildAnnotatedString {
            var from = 0
            SLOT.findAll(template).forEach { m ->
                append(template.substring(from, m.range.first))
                val x = shown[m.groupValues[1].toInt()]
                withStyle(SpanStyle(color = if (x == null) Theme.p.dim else Theme.acc, fontWeight = FontWeight.SemiBold)) { append(Lang.ui(x ?: "000")) }
                from = m.range.last + 1
            }
            append(template.substring(from))
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Theme.p.memory).padding(14.dp), Arrangement.spacedBy(12.dp)) {
            BasicText(rich, style = TextStyle(color = Theme.p.txt, fontSize = 18.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                labels.forEachIndexed { i, label ->
                    val raw = v.getOrElse(i) { "" }
                    Column(Modifier.weight(1f)) {
                        Text(label, color = Theme.p.txt.copy(alpha = .88f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        BasicTextField(
                            if (Lang.bnNum) Lang.ui(raw) else raw,
                            { s ->
                                val x = s.map { c -> if (c in '০'..'৯') '0' + (c - '০') else c }.filter { c -> c in '0'..'9' || c == '.' }.joinToString("")
                                val k = x.indexOf('.')
                                val y = (if (k < 0) x else x.substring(0, k + 1) + x.substring(k + 1).replace(".", "")).take(20)
                                v = v.toMutableList().also { it[i] = y }
                                prefs.edit().putString("pc$tab", v.joinToString("|")).apply()
                            },
                            Modifier.padding(top = 4.dp).fillMaxWidth().height(46.dp).clip(RoundedCornerShape(12.dp)).background(Theme.p.key)
                                .border(1.5.dp, Theme.p.txt.copy(alpha = .32f), RoundedCornerShape(12.dp)),
                            textStyle = TextStyle(color = Theme.p.txt, fontSize = 18.sp, textAlign = TextAlign.Center), singleLine = true,
                            cursorBrush = SolidColor(Theme.acc), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            decorationBox = { inner -> Box(Modifier.fillMaxSize().padding(horizontal = 4.dp), Alignment.Center) { inner() } }
                        )
                    }
                }
            }
        }
        val out = percent(tab, v)
        val done = out.value.isNotEmpty()
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Theme.p.panel).padding(18.dp)) {
            Text("উত্তর", color = Theme.p.dim, fontSize = 13.sp)
            Text(out.big, Modifier.padding(bottom = 6.dp), color = if (done) Theme.acc else Theme.p.dim, fontSize = 34.sp, fontWeight = FontWeight.SemiBold, lineHeight = 42.sp)
            if (out.error.isNotEmpty()) Text(out.error, color = Theme.acc, fontSize = 14.sp)
            out.rows.forEach { Line(it.first, it.second) }
            if (done) {
                val question = SLOT.replace(template) { shown[it.groupValues[1].toInt()] ?: "…" }
                val text = (listOf(question, "= " + out.big) + listOfNotNull(out.ans.ifEmpty { null }) + ("ধাপ: " + out.steps)).joinToString("\n") { Lang.ui(it) }
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Act("কপি", Modifier.weight(1f)) { copyText(context, text) }
                    Act("শেয়ার", Modifier.weight(1f)) { shareText(context, text) }
                    Act("সেভ", Modifier.weight(1f)) {
                        onSave(HistItem(System.currentTimeMillis(), question, out.value, "", "", out.steps, ""))
                        Toast.makeText(context, Lang.ui("আগের হিসাবে সেভ হয়েছে"), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        val formula = listOf(
            "সূত্র: অংশ × কত-তে ÷ মোট\nউদাহরণ: 250-তে 30 হলে 100-তে 12",
            "সূত্র: (পরের − আগের) × 100 ÷ আগের\nউদাহরণ: 250 থেকে 280 হলে 12% বৃদ্ধি",
            "সূত্র: অংশ × 100 ÷ শতাংশ\nউদাহরণ: 30 হলো সংখ্যার 12% হলে সংখ্যাটা 250"
        )[tab]
        Text(formula, color = Theme.p.dim, fontSize = 13.sp, lineHeight = 21.sp)
        Text("টিপস: 250 × 12 % বা 250 + 12 % মূল ক্যালকুলেটরেই করা যায়।", color = Theme.p.dim, fontSize = 13.sp, lineHeight = 21.sp)
        ClearButton("মুছুন", "মুছুন", false) {
            prefs.edit().remove("pc$tab").apply()
            v = read(tab)
        }
    }
}

/** পাতার নিজের ভাষা: খোলা থাকলে চালু, বের হলে অ্যাপের ভাষায় ফেরে */
@Composable
internal fun PageLanguage(prefs: android.content.SharedPreferences, key: String) {
    DisposableEffect(Unit) {
        Lang.pageEn = if (prefs.contains(key)) prefs.getBoolean(key, false) else null
        onDispose { Lang.pageEn = null }
    }
}

/** হেডারের ডানের ভাষা সুইচ (.cllang) */
@Composable
internal fun LangPill(prefs: android.content.SharedPreferences, key: String) {
    val tapCtx = androidx.compose.ui.platform.LocalContext.current
    Row(
        Modifier.height(24.dp).clip(RoundedCornerShape(8.dp)).background(Theme.p.key)
            .clickable { Feedback.tap(tapCtx); val v = !Lang.en; Lang.pageEn = v; prefs.edit().putBoolean(key, v).apply() }.padding(horizontal = 7.dp),
        Arrangement.spacedBy(3.dp), Alignment.CenterVertically
    ) {
        LineIcon("M3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0 M3 12h18 M12 3c3 3 3 15 0 18 M12 3c-3 3-3 15 0 18", Theme.p.txt, Modifier.size(11.dp))
        Text(if (Lang.en) "EN" else "বাং", color = Theme.p.txt, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
    }
}
