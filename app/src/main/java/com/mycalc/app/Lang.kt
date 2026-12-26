package com.mycalc.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit

/** ভাষা (বাংলা / English) ও বাংলা সংখ্যা */
object Lang {
    var en by mutableStateOf(false)
        private set
    var bnNum by mutableStateOf(false)
        private set
    private var prefs: SharedPreferences? = null

    fun load(context: Context) {
        val p = context.getSharedPreferences("lang", Context.MODE_PRIVATE)
        prefs = p
        en = p.getBoolean("en", false)
        bnNum = p.getBoolean("bnNum", false)
    }

    // ইংরেজি বেছে নিলে বাংলা সংখ্যা বন্ধ হয় (পুরোনো অ্যাপের মতো)
    fun setEnglish(value: Boolean) = save(value, bnNum && !value)
    fun setBnNumbers(value: Boolean) = save(en, value && !en)

    private fun save(e: Boolean, b: Boolean) {
        en = e
        bnNum = b
        prefs?.edit()?.putBoolean("en", e)?.putBoolean("bnNum", b)?.apply()
    }

    /** পর্দায় দেখানোর লেখা */
    fun ui(s: String): String = when {
        en -> english(s)
        bnNum -> buildString { s.forEach { append(if (it in '0'..'9') '০' + (it - '0') else it) } }
        else -> s
    }

    private fun english(s: String): String {
        EN[s]?.let { return it }
        for ((pattern, make) in RULES) pattern.matchEntire(s)?.let { return make(it.groupValues) }
        return s
    }
}

private val RULES: List<Pair<Regex, (List<String>) -> String>> = listOf(
    Regex("সংস্করণ (.+)") to { g -> "Version ${g[1]}" },
    Regex("নোট: (.+)") to { g -> "Note: ${g[1]}" },
    Regex("(\\d+) টি নির্বাচিত") to { g -> "${g[1]} selected" },
    Regex("(\\d+) টি হিসাব মুছে গেছে") to { g -> "${g[1]} items deleted" },
    Regex("(\\d+) টি") to { g -> "${g[1]} items" },
    Regex("(\\d+)টি হিসাব মুছে যাবে.*") to { g -> "${g[1]} items will be deleted. You can undo for a short while." },
    Regex("নতুন ভার্সন আছে: (.+)") to { g -> "New version available: ${g[1]}" },
    Regex("নামানো হচ্ছে… (.+)") to { g -> "Downloading… ${g[1]}" },
    Regex("অ্যাপ লোড (\\d+) মি\\.সে\\. · প্রথম দৃশ্য (\\d+) মি\\.সে\\.") to { g -> "App load ${g[1]} ms · first screen ${g[2]} ms" }
)

private val EN = mapOf(
    "বাদ" to "None",
    "আগে + − × ÷ চাপুন" to "Press + − × ÷ first",
    "পেস্ট হয়েছে" to "Pasted",
    "কপি করার মতো ফলাফল নেই" to "No result to copy",
    "সব" to "All",
    "আব্দুল কাদের" to "Abdul Kader",
    "ওজন, দৈর্ঘ্য, তরল, তাপমাত্রা, ডেটা ও সময় রূপান্তর" to "Weight, length, liquid, temperature, data and time conversion",
    "দৈর্ঘ্য রূপান্তর" to "Length Converter",
    "নির্বাচিত হিসাব মুছবেন?" to "Delete selected items?",
    "ফলাফল কপি" to "Copy result",
    "ডেটা রূপান্তর" to "Data Converter",
    "মুছে ফেলা হয়েছে" to "Deleted",
    "তাপমাত্রা রূপান্তর" to "Temperature Converter",
    "= চাপলে হিসাব এখানে জমা হবে" to "Press = and your calculations will appear here",
    "মুছুন" to "Delete",
    "ইন্টারনেট ছাড়াই চলে · বিজ্ঞাপন নেই · কোনো তথ্য জমা বা পাঠানো হয় না (শুধু আপডেট দেখুন চাপলে GitHub থেকে সর্বশেষ ভার্সন জানা হয়)" to "Works offline · No ads · No data is stored or sent (only when you tap Check for updates, the latest version is fetched from GitHub)",
    "শতকরা হিসাব" to "Percentage Calculator",
    "© 2026 আব্দুল কাদের" to "© 2026 Abdul Kader",
    "সংখ্যা দিন" to "Enter a number",
    "কাপড়ের হিসাব (গজ-গিরা)" to "Cloth Calculator",
    "পেস্ট" to "Paste",
    "কাঠের CFT হিসাব" to "Timber (CFT) Calculator",
    "অন্যান্য" to "More",
    "বাংলা ক্যালকুলেটর, সাথে কাপড়, কাঠ, বয়স ও ইউনিট রূপান্তরের হিসাব।" to "A Bangla calculator, plus cloth, timber, age and unit conversion tools.",
    "কপি" to "Copy",
    "দেখা হচ্ছে…" to "Checking…",
    "ওজন রূপান্তর" to "Weight Converter",
    "আপডেট দেখা যায়নি। ইন্টারনেট চালু আছে কিনা দেখে পরে চেষ্টা করুন।" to "Could not check for updates. Check your internet connection and try again later.",
    "মেমোরি ও আগের হিসাবের ইতিহাস" to "Memory and calculation history",
    "সংখ্যা পাওয়া যায়নি" to "No number found",
    "গতকাল" to "Yesterday",
    "সব মুছুন" to "Delete all",
    "কপি হয়েছে" to "Copied",
    "আপডেট আছে কিনা দেখুন" to "Check for updates",
    "সাধারণ মোড" to "Standard mode",
    "আগের হিসাব" to "History",
    "তৈরি করেছেন" to "Made by",
    "নতুন ভার্সন ডাউনলোড করুন" to "Download new version",
    "তরল রূপান্তর" to "Liquid Converter",
    "আজ" to "Today",
    "রূপান্তর" to "Converters",
    "সেটিংস" to "Settings",
    "✖ দেখা যায়নি" to "✖ Could not check",
    "বয়সের ক্যালকুলেটর" to "Age Calculator",
    "কোডিং সহায়তা · Claude AI" to "Coding assistance · Claude AI",
    "সব হিসাব মুছবেন?" to "Delete all history?",
    "হিসাবসহ কপি" to "Copy with expression",
    "এখনো কোনো হিসাব নেই" to "No history yet",
    "ক্যালকুলেটর মোড" to "Calculator mode",
    "বাতিল" to "Cancel",
    "সংখ্যা অনেক বড়" to "Number too large",
    "ফিরিয়ে আনুন" to "Undo",
    "ত্রুটি" to "Error",
    "✔ সর্বশেষ ভার্সনেই আছেন" to "✔ You are on the latest version",
    "অ্যাবাউট" to "About",
    "হিসাব" to "Calculators",
    "সময় রূপান্তর" to "Time Converter",
    "অক্টোবর" to "October",
    "আগস্ট" to "August",
    "এপ্রিল" to "April",
    "জানুয়ারি" to "January",
    "জুন" to "June",
    "জুলাই" to "July",
    "ডিসেম্বর" to "December",
    "নভেম্বর" to "November",
    "ফেব্রুয়ারি" to "February",
    "মার্চ" to "March",
    "মে" to "May",
    "সেপ্টেম্বর" to "September",
    "ভোর" to "Dawn",
    "সকাল" to "Morning",
    "দুপুর" to "Noon",
    "বিকাল" to "Afternoon",
    "সন্ধ্যা" to "Evening",
    "রাত" to "Night",
    "অনুমতি চালু করে ফিরে এসে আবার বোতামটি চাপুন।" to "Allow the permission, come back and tap the button again.",
    "অ্যাপের ভেতরে নামানো যায়নি।" to "Could not download inside the app.",
    "আবার চেষ্টা করুন" to "Try again",
    "ইনস্টল করুন" to "Install",
    "ইনস্টলের পর্দায় \"ইনস্টল\" বা \"আপডেট\" চাপুন।" to "Tap \"Install\" or \"Update\" on the install screen.",
    "চাপলে অ্যাপের ভেতরেই নামবে, তারপর \"ইনস্টল\" চাপুন।" to "It downloads inside the app, then tap \"Install\".",
    "এটা পরের ধাপে আসবে" to "Coming in a later step",
    "নামানো হচ্ছে…" to "Downloading…",
    "বন্ধ করুন" to "Close",
    "ব্রাউজারে ডাউনলোড পাতা খুলুন" to "Open download page in browser",
    "ভাষা" to "Language",
    "বাংলা সংখ্যা" to "Bangla numerals"
)

/** এই প্যাকেজের সব Text এখান দিয়ে যায়, তাই ভাষা এক জায়গাতেই বদলায় */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    softWrap: Boolean = true,
    style: TextStyle = LocalTextStyle.current
) {
    val content = LocalContentColor.current
    val final = color.takeOrElse { style.color.takeOrElse { content } }
    var merged = style.merge(
        TextStyle(
            color = final, fontSize = fontSize, fontWeight = fontWeight,
            letterSpacing = letterSpacing, lineHeight = lineHeight
        )
    )
    if (textAlign != null) merged = merged.merge(TextStyle(textAlign = textAlign))
    BasicText(Lang.ui(text), modifier, merged, maxLines = maxLines, softWrap = softWrap)
}
