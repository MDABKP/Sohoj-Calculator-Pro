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
    private var appEn by mutableStateOf(false)
    /** কোনো পাতার নিজের ভাষা (হেডারের সুইচ); null হলে অ্যাপের ভাষা */
    var pageEn by mutableStateOf<Boolean?>(null)
    val en: Boolean get() = pageEn ?: appEn
    var bnNum by mutableStateOf(false)
        private set
    private var prefs: SharedPreferences? = null

    fun load(context: Context) {
        val p = context.getSharedPreferences("lang", Context.MODE_PRIVATE)
        prefs = p
        appEn = p.getBoolean("en", false)
        bnNum = p.getBoolean("bnNum", false)
    }

    fun setEnglish(value: Boolean) = save(value, bnNum)
    fun setBnNumbers(value: Boolean) = save(en, value)

    private fun save(e: Boolean, b: Boolean) {
        appEn = e
        bnNum = b
        prefs?.edit()?.putBoolean("en", e)?.putBoolean("bnNum", b)?.apply()
    }

    /** পর্দায় দেখানোর লেখা */
    fun ui(s: String): String = when {
        en -> digits(english(s))
        else -> digits(s)
    }

    private fun digits(s: String): String =
        if (!bnNum) s else buildString { s.forEach { append(if (it in '0'..'9') '০' + (it - '0') else it) } }

    private fun english(s: String): String {
        SETTINGS_EN[s]?.let { return it }
        EN[s]?.let { return it }
        for ((pattern, make) in RULES) pattern.matchEntire(s)?.let { return make(it.groupValues) }
        return s
    }
}

private val RULES: List<Pair<Regex, (List<String>) -> String>> = listOf(
    Regex("(?s)(.*(কাঠ|CFT|ঘনমিটার|বেড়|পুরুত্ব|প্রস্থ|দৈর্ঘ্য|ছাল).*)") to { g -> woodEnglish(g[1]) },
    Regex("সংস্করণ (.+)") to { g -> "Version ${g[1]}" },
    Regex("নোট: (.+)") to { g -> "Note: " + g[1].replace(Regex("\\(([^()]*)-এর ([^()]*%)\\)"), "($2 of $1)") },
    Regex("(\\d+) বছর (\\d+) মাস (\\d+) দিন") to { g -> "${g[1]} years ${g[2]} months ${g[3]} days" },
    Regex("([\\d,]+) সপ্তাহ (\\d+) দিন") to { g -> "${g[1]} weeks ${g[2]} days" },
    Regex("আজই! 🎉 \\((\\d+) বছর পূর্ণ\\)") to { g -> "Today! 🎉 (turned ${g[1]})" },
    Regex("(\\d+) দিন বাকি \\((.+), (\\d+) বছর পূর্ণ হবে\\)") to { g -> "${g[1]} days left (${Lang.ui(g[2])}, turning ${g[3]})" },
    Regex("(.+)% বৃদ্ধি") to { g -> "${g[1]}% increase" },
    Regex("(.+)% হ্রাস") to { g -> "${g[1]}% decrease" },
    Regex("(\\d+) টি নির্বাচিত") to { g -> "${g[1]} selected" },
    Regex("(\\d+) টি হিসাব মুছে গেছে") to { g -> "${g[1]} items deleted" },
    Regex("(\\d+) টি") to { g -> "${g[1]} items" },
    Regex("(\\d+)টি হিসাব মুছে যাবে.*") to { g -> "${g[1]} items will be deleted. You can undo for a short while." },
    Regex("নতুন ভার্সন আছে: (.+)") to { g -> "New version available: ${g[1]}" },
    Regex("নামানো হচ্ছে… (.+)") to { g -> "Downloading… ${g[1]}" },
    Regex("অ্যাপ লোড (\\d+) মি\\.সে\\. · প্রথম দৃশ্য (\\d+) মি\\.সে\\.") to { g -> "App load ${g[1]} ms · first screen ${g[2]} ms" },
    Regex("(\\S+)-তে (\\S+) হলে (\\S+)-তে (\\S+) হয়") to { g -> "If ${g[2]} out of ${g[1]}, then ${g[4]} out of ${g[3]}" },
    Regex("ধাপ: (.+)") to { g -> "Steps: ${g[1]}" },
    // কাপড়ের হিসাবের সংখ্যাসহ লেখা (সবার শেষে থাকবে)
    Regex("(?s)(.*(গজ|গিরা|ইঞ্চি|কাপড়|মোট|দাম|\\d নং).*)") to { g -> clothEnglish(g[1]) }
)

private val EN = mapOf(
    "ফুট" to "ft", "হাত" to "Hat", "সব মুছুন" to "Clear all",
    "দিন বাছুন" to "Choose day", "মাস বাছুন" to "Choose month", "সাল বাছুন" to "Choose year",
    "অংশ" to "Part",
    "আগের সংখ্যা" to "Old number",
    "পরের সংখ্যা" to "New number",
    "আগের সংখ্যা ০ হলে হার বের করা যায় না" to "Cannot find the rate when the old number is 0",
    "আজকের তারিখ" to "Today",
    "উত্তর" to "Answer",
    "কত-তে" to "Out of",
    "কোন তারিখ পর্যন্ত" to "Up to which date",
    "কোনো পরিবর্তন নেই" to "No change",
    "জন্মতারিখ" to "Date of birth",
    "জন্মতারিখ শেষ তারিখের আগে হতে হবে" to "Date of birth must be before the end date",
    "জন্মবার" to "Born on",
    "দিন" to "Day",
    "মাস" to "Month",
    "সাল" to "Year",
    "দুটো তারিখই ঠিকভাবে দিন" to "Enter both dates correctly",
    "ধাপ" to "Steps",
    "পরের জন্মদিন" to "Next birthday",
    "বয়স" to "Age",
    "বয়সের হিসাব" to "Age result",
    "বাড়া-কমা" to "Change %",
    "ভুল" to "Error",
    "মূল সংখ্যা" to "Original number",
    "মোট ঘণ্টা" to "Total hours",
    "মোট দিন" to "Total days",
    "মোট মাস" to "Total months",
    "মোট সপ্তাহ" to "Total weeks",
    "মোট সংখ্যা" to "Total",
    "মোট সংখ্যা ০ হলে হিসাব করা যায় না" to "Cannot calculate when the total is 0",
    "শতকরা কত" to "Percentage",
    "শতাংশ %" to "Percent %",
    "শতাংশ ০ হলে মূল সংখ্যা বের করা যায় না" to "Cannot find the number when the percent is 0",
    "সংখ্যাটি অনেক বড়" to "The number is too large",
    "শেয়ার" to "Share",
    "রবিবার" to "Sunday",
    "সোমবার" to "Monday",
    "মঙ্গলবার" to "Tuesday",
    "বুধবার" to "Wednesday",
    "বৃহস্পতিবার" to "Thursday",
    "শুক্রবার" to "Friday",
    "শনিবার" to "Saturday",
    "দোকান মোড" to "Shop mode",
    "দোকান" to "Shop", "সাধারণ" to "Standard",
    "এটি সাধারণ মোডের হিসাব" to "This is a Normal mode calculation", "এটি দোকান মোডের হিসাব" to "This is a Shop mode calculation",
    "স্টার্টআপ অ্যানিমেশন" to "Startup animation", "বন্ধ" to "Off", "লোগো" to "Logo", "কি বসা" to "Keys landing",
    "ফুল ফোটা" to "Bloom", "রূপান্তর" to "Morph", "স্টার্টআপ · মেনু · ফলাফল" to "Startup · Menu · Result",
    "যান্ত্রিক" to "Mechanical", "নরম" to "Soft", "সুরেলা" to "Melodic",
    "সাউন্ড ও ভাইব্রেশন" to "Sound & vibration",
    "সাউন্ড · ভলিউম · ভাইব্রেশন" to "Sound · Volume · Vibration",
    "সাউন্ড" to "Sound",
    "ভলিউম" to "Volume",
    "ভাইব্রেশন" to "Vibration",
    "ডার্ক · লাইট · রঙিন" to "Dark · Light · Colorful",
    "কী ইফেক্ট" to "Key effect",
    "কী ইফেক্ট · কালার" to "Key effect · Color",
    "কী ইফেক্ট কালার" to "Key effect color",
    "বাটন চাপলে রঙ ঝলকাবে" to "Color flashes when you tap a button",
    "অ্যানিমেশন" to "Animation",
    "মেনু · ফলাফল · মুছা" to "Menu · Result · Delete",
    "মেনুর গতি" to "Menu speed",
    "দ্রুত" to "Fast",
    "স্বাভাবিক" to "Normal",
    "ধীর" to "Slow",
    "ফলাফলের নড়াচড়া" to "Result motion",
    "= চাপলে ফলাফল ওপরে উঠে আসবে" to "Result rises up when you press =",
    "মুছার নড়াচড়া" to "Delete motion",
    "⌫ চাপলে সংখ্যা মুছার নড়াচড়া দেখাবে" to "Show motion when you press ⌫",
    "ভাষা · বাংলা সংখ্যা" to "Language · Bangla numerals",
    "কমার ধরন" to "Comma style",
    "আন্তর্জাতিক" to "International",
    "লাখ-কোটি" to "Lakh-Crore",
    "ডিফল্ট সেটিংসে ফেরান" to "Restore default settings",
    "ক্লিক" to "Click",
    "কাঠ" to "Wood",
    "কিবোর্ড" to "Keyboard",
    "টিক" to "Tick",
    "নরম" to "Soft",
    "বিপ" to "Beep",
    "বুদবুদ" to "Bubble",
    "ফোঁটা" to "Drop",
    "ম্যারিম্বা" to "Marimba",
    "ঘণ্টা" to "Bell",
    "নিচু, চৌকো সুর" to "Low, square tone",
    "কাঠের ঠোকার মতো, ছোট ও স্পষ্ট" to "Like a wood knock, short and crisp",
    "যান্ত্রিক কিবোর্ডের ক্লিকি খট" to "Clicky mechanical keyboard",
    "ছোট ও উঁচু সুর" to "Short, high tone",
    "মোলায়েম কিবোর্ডের মতো" to "Like a soft keyboard",
    "পুরনো ক্যালকুলেটরের মতো" to "Like an old calculator",
    "নিচ থেকে উঠে যাওয়া নরম সুর" to "Soft rising tone",
    "পানির ফোঁটার মতো নেমে যায়" to "Falls like a water drop",
    "হালকা বাদ্যযন্ত্রের মতো, মিষ্টি" to "Light and sweet, like an instrument",
    "ছোট ঘণ্টির টুং" to "A small bell ding",
    "থিম" to "Theme",
    "ডার্ক" to "Dark",
    "লাইট" to "Light",
    "গভীর নীল" to "Deep Blue",
    "ক্রিম" to "Cream",
    "মিশ্র" to "Mixed",
    "রঙিন" to "Colorful",
    "পেস্টেল" to "Pastel",
    "মিশ্র হালকা" to "Mixed Light",
    "রঙিন হালকা" to "Colorful Light",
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
    "হিসাবের নোট দেখান" to "Show calculation note",
    "হিসাবের নোট" to "Calculation note",
    "দেখান বা লুকান" to "Show or hide",
    "ফলাফলের নিচে ও আগের হিসাবে" to "Below the result and in history",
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
    "গজ-গিরা\n→ ইঞ্চি" to "Goj-Gira\n→ Inches",
    "গিরা\n→ গজ-গিরা" to "Gira\n→ Goj-Gira",
    "ইঞ্চি\n→ গজ-গিরা" to "Inch\n→ Goj-Gira",
    "ইঞ্চি থেকে গজ-গিরা" to "Inches to Goj-Gira",
    "গিরা থেকে গজ-গিরা" to "Gira to Goj-Gira",
    "গজ-গিরা থেকে ইঞ্চি" to "Goj-Gira to Inches",
    "১ গজ = 36 ইঞ্চি = 16 গিরা\n১ গিরা = 2.25 ইঞ্চি" to "1 Goj (yard) = 36 in = 16 Gira\n1 Gira = 2.25 in",
    "১ গজ = 16 গিরা" to "1 Goj (yard) = 16 Gira",
    "১ গজ = 36 ইঞ্চি\n১ গিরা = 2.25 ইঞ্চি" to "1 Goj (yard) = 36 in\n1 Gira = 2.25 in",
    "কাপড়ের হিসাব" to "Cloth Calculator",
    "ইঞ্চি" to "Inch",
    "গিরা" to "Gira",
    "গজ" to "Goj (yard)",
    "পিস" to "Pieces",
    "দর (৳)" to "Rate (৳)",
    "সব পিসের দর (৳/গজ)" to "Rate for all pieces (৳/Goj)",
    "সারিতে আলাদা দর না দিলে এই দরটা ধরা হবে" to "This rate is used when a row has no rate of its own",
    "+ আরেকটা যোগ করুন" to "+ Add another",
    "সেভ" to "Save",
    "আগের হিসাবে সেভ হয়েছে" to "Saved to history",
    "এই হিসাব মুছুন" to "Clear this calculation",
    "নিশ্চিত? আবার চাপুন" to "Sure? Press again",
    "সর্বোচ্চ 60টি সারি" to "Maximum 60 rows",
    "মোট" to "Total",
    "মোট দাম" to "Total price",
    "শতকরা\nকত" to "Percent\nof",
    "বাড়া-কমার\nহার" to "Increase /\ndecrease",
    "মূল\nসংখ্যা" to "Original\nnumber",
    "মানে" to "Meaning",
    "ফারাক" to "Difference",
    "আবার চাপুন" to "Press again",
    "হিসাব করা তারিখ" to "Calculated up to",
    "দুটো তারিখই ঠিকভাবে দিন (দিন, মাস ও 4 অঙ্কের সাল)" to "Enter both dates correctly (day, month and 4-digit year)",
    "সূত্র: অংশ × কত-তে ÷ মোট\nউদাহরণ: 250-তে 30 হলে 100-তে 12" to "Formula: Part × Out of ÷ Total\nExample: 30 out of 250 is 12 out of 100",
    "সূত্র: (পরের − আগের) × 100 ÷ আগের\nউদাহরণ: 250 থেকে 280 হলে 12% বৃদ্ধি" to "Formula: (New − Old) × 100 ÷ Old\nExample: 250 to 280 is a 12% increase",
    "সূত্র: অংশ × 100 ÷ শতাংশ\nউদাহরণ: 30 হলো সংখ্যার 12% হলে সংখ্যাটা 250" to "Formula: Part × 100 ÷ Percent\nExample: if 30 is 12% of a number, the number is 250",
    "টিপস: 250 × 12 % বা 250 + 12 % মূল ক্যালকুলেটরেই করা যায়।" to "Tip: 250 × 12 % or 250 + 12 % works in the main calculator.",
    "সাউন্ডের ধরন" to "Sound type",
    "মেনু মোশন" to "Menu motion",
    "বাজান" to "Play",
    "ডিফল্ট সেটিংসে ফেরানো হয়েছে" to "Default settings restored",
    "স্টার্টআপ · মেনু · ফলাফল · মুছা" to "Startup · Menu · Result · Delete",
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

// সেটিংস পেজের ইংরেজি, পুরোনো অ্যাপ থেকে
private val SETTINGS_EN = mapOf(
    "সেটিংস" to "Settings",
    "সাউন্ড ও ভাইব্রেশন" to "Sound & Vibration",
    "অ্যানিমেশন" to "Animations",
    "স্টার্টআপ · মেনু · ফলাফল · মুছা" to "Startup · Menu · Result · Delete",
    "স্টার্টআপ অ্যানিমেশন" to "Startup animation",
    "কি বসা" to "Keys drop",
    "ফুল ফোটা" to "Flower bloom",
    "রূপান্তর" to "Morph",
    "লোগো" to "Logo",
    "বন্ধ" to "Off",
    "মেনু মোশন" to "Menu motion",
    "কী ইফেক্ট" to "Key effects",
    "কী ইফেক্ট · কালার" to "Key effects · Color",
    "বাটন চাপলে রঙ ঝলকাবে" to "Buttons flash a color when pressed",
    "= চাপলে ফলাফল ওপরে উঠে আসবে" to "The result slides up when you press =",
    "⌫ চাপলে সংখ্যা মুছার নড়াচড়া দেখাবে" to "Shows a motion when ⌫ deletes digits",
    "ভাষা · বাংলা সংখ্যা" to "Language · Bengali digits",
    "বাংলা সংখ্যা" to "Bengali digits",
    "লাখ-কোটি" to "Lakh-crore",
    "ডিফল্ট সেটিংসে ফেরান" to "Reset to default settings",
    "কাঠের ঠোকার মতো, ছোট ও স্পষ্ট" to "Like a wooden tap, short and clear",
    "যান্ত্রিক কিবোর্ডের ক্লিকি খট" to "Clicky mechanical-keyboard clack",
    "মোলায়েম কিবোর্ডের মতো" to "Like a gentle keyboard",
    "নিচ থেকে উঠে যাওয়া নরম সুর" to "Soft tone rising upward",
    "ছোট ঘণ্টির টুং" to "A small bell's ting",
    "যান্ত্রিক" to "Mechanical",
    "সুরেলা" to "Melodic",
    "নরম" to "Soft"
)
