package com.mycalc.app

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

/* index.html-এর সাধারণ মোডের হিসাব, হুবহু অনুবাদ। এখানে Android-এর কিছু নেই। */

/** নির্ভুল ভগ্নাংশ n/d। d == 0 মানে অসংজ্ঞায়িত (০ দিয়ে ভাগ)। */
class Q private constructor(val n: BigInteger, val d: BigInteger) {
    val nan get() = d.signum() == 0
    operator fun plus(b: Q) = if (nan || b.nan) NAN else of(n * b.d + b.n * d, d * b.d)
    operator fun minus(b: Q) = if (nan || b.nan) NAN else of(n * b.d - b.n * d, d * b.d)
    operator fun times(b: Q) = if (nan || b.nan) NAN else of(n * b.n, d * b.d)
    operator fun div(b: Q) = if (nan || b.nan || b.n.signum() == 0) NAN else of(n * b.d, d * b.n)
    operator fun unaryMinus() = if (nan) this else Q(n.negate(), d)
    fun abs() = if (nan || n.signum() >= 0) this else -this

    /** sig অঙ্কে গোল: মান = first × 10^(-second) */
    private fun sig(sig: Int): Pair<BigInteger, Int> {
        val neg = n.signum() < 0
        val a = n.abs()
        val lo = BigInteger.TEN.pow(sig - 1)
        val hi = BigInteger.TEN.pow(sig)
        var s = sig - (a.toString().length - d.toString().length)
        var num = a
        var den = d
        var i = BigInteger.ZERO
        for (g in 0 until 8) {
            num = if (s > 0) a * BigInteger.TEN.pow(s) else a
            den = if (s < 0) d * BigInteger.TEN.pow(-s) else d
            i = num / den
            if (i < lo) s++ else if (i >= hi) s-- else break
        }
        i = (num * TWO + den) / (den * TWO)
        if (i >= hi) { i /= BigInteger.TEN; s-- }
        return Pair(if (neg) i.negate() else i, s)
    }

    fun toNum(): Double {
        if (nan) return Double.NaN
        if (n.signum() == 0) return 0.0
        val r = sig(15)
        return "${r.first}E${-r.second}".toDouble()
    }

    /** খুব বড় ভগ্নাংশ হলে ৬০ অঙ্কে ছাঁটা */
    fun cap(): Q {
        if (nan || (n.toString().length <= 300 && d.toString().length <= 300)) return this
        val r = sig(60)
        return if (r.second >= 0) of(r.first, BigInteger.TEN.pow(r.second))
        else of(r.first * BigInteger.TEN.pow(-r.second), BigInteger.ONE)
    }

    override fun toString() = "$n/$d"

    companion object {
        private val TWO = BigInteger.valueOf(2)
        val NAN = Q(BigInteger.ZERO, BigInteger.ZERO)
        val ZERO = Q(BigInteger.ZERO, BigInteger.ONE)
        val HUNDRED = Q(BigInteger.valueOf(100), BigInteger.ONE)
        fun of(n0: BigInteger, d0: BigInteger): Q {
            if (d0.signum() == 0) return NAN
            var n = n0
            var d = d0
            if (d.signum() < 0) { n = n.negate(); d = d.negate() }
            val g = n.gcd(d)
            if (g > BigInteger.ONE) { n /= g; d /= g }
            return Q(n, d)
        }
        /** "12.50" -> ভগ্নাংশ */
        fun lit(s: String): Q? {
            val m = Regex("^(\\d*)\\.?(\\d*)$").find(s) ?: return null
            val f = m.groupValues[2]
            val digits = m.groupValues[1].ifEmpty { "0" } + f
            return of(BigInteger(digits), BigInteger.TEN.pow(f.length))
        }
        fun parse(s: String): Q? {
            val m = Regex("^(-?\\d{1,400})/(\\d{1,400})$").find(s) ?: return null
            val d = BigInteger(m.groupValues[2])
            return if (d.signum() <= 0) null else of(BigInteger(m.groupValues[1]), d)
        }
    }
}

/** একটা সংখ্যার লুকানো পূর্ণ মান (যেমন ১০÷৩ এর আসল ১০/৩) */
data class Tok(val s: String, val at: Int, val a: Q)

private const val OPS = "+×÷−"
private val SENT = "7".repeat(16)
private const val MAXD = 15

/** JS-এর parseFloat(x.toPrecision(p)) এর লেখা রূপ, e ছাড়া */
fun plain(x: Double, p: Int = 15): String {
    if (x == 0.0) return "0"
    return BigDecimal(x).round(MathContext(p, RoundingMode.HALF_UP)).stripTrailingZeros().toPlainString()
}

/** JS-এর String(n): যত কম অঙ্কে সংখ্যাটা ঠিক থাকে */
private fun jsNum(x: Double): String {
    for (p in 1..16) { val s = plain(x, p); if (s.toDouble() == x) return s }
    return plain(x, 17)
}

/** লাখ-কোটি পদ্ধতিতে কমা */
fun fmtNum(s: String): String {
    val p = s.split(".").toMutableList()
    val group = if (Cfg.cg == "intl") "\\B(?=(\\d{3})+(?!\\d))" else "\\B(?=(\\d\\d)*\\d{3}(?!\\d))"
    p[0] = p[0].replace(Regex(group), ",")
    return p.joinToString(".")
}

fun fmtExpr(e: String): String =
    Regex("\\d+\\.?\\d*|\\.\\d+").replace(e) { fmtNum(it.value) }
        .replace(Regex("([+×÷−])"), " $1 ")
        .replace(Regex("([+×÷])\\s+−\\s+"), "$1 −")
        .replace(Regex("\\(\\s*−"), "(−")
        .replaceFirst(Regex("^\\s*−\\s*"), "−")
        .trim()

fun fmtVal(n: Double): String {
    if (n.isNaN() || n.isInfinite()) return "ত্রুটি"
    if (Math.abs(n) >= 1e15) {
        val b = BigDecimal(n).round(MathContext(15, RoundingMode.HALF_UP))
        val digits = b.unscaledValue().abs().toString()
        val exp = digits.length - 1 - b.scale()
        val frac = digits.substring(1).trimEnd('0')
        val s = (if (n < 0) "-" else "") + digits.substring(0, 1) +
            (if (frac.isEmpty()) "" else ".$frac") + "e" + exp
        return s.replaceFirst("-", "−")
    }
    return fmtNum(plain(n)).replaceFirst("-", "−")
}

private fun grpStart(t: String, i: Int): Int {
    var d = 0
    var k = i - 1
    while (k >= 0) {
        if (t[k] == ')') d++
        else if (t[k] == '(') { if (d == 0) return k + 1; d-- }
        k--
    }
    return 0
}

class Engine {
    var expr = ""; private set
    var lastExpr = ""; private set
    var done = false; private set
    private var isErr = false
    private var memory = 0.0
    private var memQ: Q? = null
    private var hqv: List<Tok>? = null
    private var lastTok: Pair<String, List<Tok>>? = null
    private var pnote = ""
    private var pnoteRes = ""
    private var otherMode = false
    private var lastQ: Q = Q.ZERO
    /** ছোট বার্তা দেখানোর জন্য */
    var toast: (String) -> Unit = {}
    /** নতুন হিসাব ইতিহাসে জমা করার জন্য */
    var onHistory: (HistItem) -> Unit = {}

    /* ---------- নির্ভুল মান ---------- */
    private fun tokValid(e: String, t: Tok): Boolean {
        if (t.at < 0 || t.at + t.s.length > e.length) return false
        if (e.substring(t.at, t.at + t.s.length) != t.s) return false
        fun num(i: Int) = i in e.indices && (e[i] in '0'..'9' || e[i] == '.')
        return !num(t.at - 1) && !num(t.at + t.s.length)
    }
    private fun validToks(e: String): List<Tok> =
        (hqv ?: emptyList()).filter { tokValid(e, it) }.associateBy { it.at }.values.sortedBy { it.at }

    private fun setHid(s: String, q: Q): List<Tok>? {
        if (q.nan) return null
        val neg = s.startsWith("−")
        val d = if (neg) s.substring(1) else s
        if (!Regex("^\\d+\\.?\\d*$").matches(d)) return null
        val a = q.cap().abs()
        if (a.toNum() != d.toDouble()) return null
        return listOf(Tok(d, if (neg) 1 else 0, a))
    }

    /* ---------- হিসাব: গুণ-ভাগ আগে, % ফোন ক্যালকুলেটরের মতো ---------- */
    private fun calcQ(t: String, toks: List<Q>): Q? {
        var i = 0
        var bad = false
        val numRx = Regex("\\d+\\.?\\d*|\\.\\d+")
        fun at(k: Int) = if (k < t.length) t[k] else ' '
        fun parseEx(): Q {
            fun prim(): Q {
                val c = at(i)
                if (c == '-') { i++; return -prim() }
                if (c == '+') { i++; if (at(i) == '+') { bad = true; return Q.NAN }; return prim() }
                if (c == '(') {
                    i++
                    val v = parseEx()
                    if (at(i) != ')') { bad = true; return Q.NAN }
                    i++
                    return v
                }
                val m = numRx.matchAt(t, i)
                if (m == null) { bad = true; return Q.NAN }
                i += m.value.length
                val s = m.value
                if (s.length > SENT.length && s.startsWith(SENT)) {
                    val k = s.substring(SENT.length).toIntOrNull()
                    if (k != null && k < toks.size) return toks[k]
                }
                return Q.lit(s) ?: Q.NAN
            }
            fun term(): Q {
                var a = prim()
                while (!bad && (at(i) == '*' || at(i) == '/')) {
                    val o = t[i++]
                    val b = prim()
                    a = if (o == '*') a * b else a / b
                }
                return a
            }
            var a = term()
            while (!bad && (at(i) == '+' || at(i) == '-')) {
                val o = t[i++]
                if (o == '+' && at(i) == '+') { bad = true; return Q.NAN }
                val b = term()
                a = if (o == '+') a + b else a - b
            }
            return a
        }
        val v = parseEx()
        return if (bad || i < t.length) null else v
    }

    private fun eval(input: String): Double? = if (Cfg.shop) parseLTR(input) else evalNormal(input)

    private fun evalNormal(input: String, legacy: Boolean = false): Double? {
        var e = input
        val vt = validToks(e)
        for (j in vt.indices.reversed()) {
            e = e.substring(0, vt[j].at) + SENT + j + e.substring(vt[j].at + vt[j].s.length)
        }
        var t = e.replace('×', '*').replace('÷', '/').replace('−', '-')
        val tail = Regex("[+\\-*/.(]+$")
        t = t.replaceFirst(tail, "")
        val rxA = Regex(if (legacy) "(?<=[\\d)])([+\\-])()(\\d+\\.?\\d*|\\.\\d+)%(?![*/])" else "(?<=[\\d)%])([+\\-])(-?)(\\d+\\.?\\d*|\\.\\d+)%(?![*/])")
        var from = 0
        while (from <= t.length) {
            val m = rxA.find(t, from) ?: break
            val st = grpStart(t, m.range.first)
            val l = t.substring(st, m.range.first)
            /* বাঁ দিকে শুধু হার থাকলে (10%+5%) সরল যোগ-বিয়োগ */
            val rest = l.replace(Regex("(\\d+\\.?\\d*|\\.\\d+)%"), "")
            if (!legacy && rest.none { it in '0'..'9' || it == '.' }) { from = m.range.last + 1; continue }
            val (op, sign, num) = m.destructured
            t = t.substring(0, st) + "(" + l + op + "((" + l + ")*" + sign + num + "/100))" +
                t.substring(m.range.last + 1)
            from = 0
        }
        t = t.replace(Regex("(\\d+\\.?\\d*|\\.\\d+|\\))%"), "($1/100)")
        t = t.replace(Regex("(^|[^\\d.])0+(?=\\d)"), "$1")
        t = t.replaceFirst(tail, "")
        if (t.isEmpty() || !Regex("^[\\d+\\-*/.()\\s]+$").matches(t)) return null
        val q = calcQ(t, vt.map { it.a }) ?: return null
        lastQ = q
        return q.toNum()
    }

    /* ---------- % এর নোট ---------- */
    private fun noteFor(e: String, value: Double) = if (Cfg.shop) noteShop(e, value) else noteNormal(e, value)

    /* ---------- দোকান মোড: হাত-ক্যালকুলেটরের মতো বাঁ থেকে ডানে ---------- */
    private fun parseLTR(e: String): Double? {
        var i = 0
        val numRx = Regex("\\d+\\.?\\d*|\\.\\d*")
        fun at(k: Int) = if (k < e.length) e[k] else ' '
        fun seq(inner: Boolean): Pair<Q, Boolean>? {
            fun num(): Q? {
                var neg = false
                while (at(i) == '−') { neg = !neg; i++ }
                val v: Q
                if (at(i) == '(') {
                    i++
                    val g = seq(true) ?: return null
                    if (g.second || at(i) != ')') return null
                    i++
                    v = g.first
                } else {
                    val m = numRx.matchAt(e, i) ?: return null
                    v = hqv?.firstOrNull { it.at == i && it.s == m.value && tokValid(e, it) }?.a ?: Q.lit(m.value) ?: return null
                    i += m.value.length
                }
                return if (neg) -v else v
            }
            var a = num() ?: return null
            var pure = false
            var trail = false
            if (at(i) == '%') { a = a / Q.HUNDRED; i++; pure = true }
            while (i < e.length && !(inner && at(i) == ')')) {
                val op = e[i]
                if (op !in OPS) return null
                i++
                val b = num()
                if (b == null) { trail = true; break }
                val pc = at(i) == '%'
                if (pc) i++
                val addSub = op == '+' || op == '−'
                if (pc && !(pure && addSub)) {
                    val p = a * b / Q.HUNDRED
                    a = when (op) { '+' -> a + p; '−' -> a - p; '×' -> p; else -> a * Q.HUNDRED / b }
                } else {
                    val c = if (pc) b / Q.HUNDRED else b
                    a = when (op) { '+' -> a + c; '−' -> a - c; '×' -> a * c; else -> a / c }
                }
                pure = pure && pc && !addSub
            }
            return Pair(a, trail)
        }
        val r = seq(false) ?: return null
        if (i < e.length) return null
        lastQ = r.first
        return r.first.toNum()
    }

    private fun fin(x: Double?) = x != null && !x.isNaN() && !x.isInfinite()

    /** % থাকলে বন্ধনীসহ পুরো অঙ্কটা খুলে দেখায় */
    private fun pctShop(e: String, value: Double): String {
        val rx = Regex("(?<=[\\d)])([+−×÷])(\\d+\\.?\\d*|\\.\\d+)%")
        if (!rx.containsMatchIn(e)) return ""
        var d = e
        var g = 0
        while (g++ < 30) {
            val m = rx.find(d) ?: break
            var op = m.groupValues[1]
            val n = m.groupValues[2]
            val rest = d.substring(m.range.last + 1)
            if (op == "×" || op == "÷") {
                d = d.substring(0, m.range.first) + (if (op == "×") "×$n÷100" else "×100÷$n") + rest
                continue
            }
            val st = grpStart(d, m.range.first)
            val l = d.substring(st, m.range.first)
            val lv = eval(l)
            if (!fin(lv)) return ""
            var amt = plain(lv!! * n.toDouble() / 100, 12).toDouble()
            if (amt < 0) { amt = -amt; op = if (op == "+") "−" else "+" }
            val seg = l + op + jsNum(amt)
            val wrap = rest.startsWith("×") || rest.startsWith("÷")
            d = d.substring(0, st) + (if (wrap) "($seg)" else seg) + rest
        }
        val v2 = eval(d)
        return if (!fin(v2) || Math.abs(v2!! - value) > Math.abs(value) * 1e-9 + 1e-12) "" else d
    }

    /** গণিতের নিয়মে ফল আলাদা হলে যোগ-বিয়োগ অংশে বন্ধনী */
    private fun wrapLow(s: String): String {
        var i = 0
        val numRx = Regex("\\d+\\.?\\d*|\\.\\d+")
        fun atom(): String? {
            val st = i
            if (i < s.length && s[i] == '−') i++
            if (i < s.length && s[i] == '(') {
                var d = 0
                while (i < s.length) {
                    if (s[i] == '(') d++ else if (s[i] == ')') { d--; if (d == 0) { i++; break } }
                    i++
                }
                if (d != 0) return null
            } else i += (numRx.matchAt(s, i) ?: return null).value.length
            val t = s.substring(st, i)
            val g = Regex("^(−?)\\((.*)\\)$").find(t) ?: return t
            return g.groupValues[1] + "(" + wrapLow(g.groupValues[2]) + ")"
        }
        var cur = atom() ?: return s
        var low = false
        while (i < s.length) {
            val op = s[i++]
            if (op !in OPS) return s
            val b = atom() ?: return s
            if ((op == '×' || op == '÷') && low) { cur = "($cur)"; low = false }
            cur += "$op$b"
            if (op == '+' || op == '−') low = true
        }
        return cur
    }

    /** শুরুতে শতাংশ দিয়ে যোগ-বিয়োগ, যেমন (10%+5%)×2 */
    private fun pctFirstShop(e: String): String {
        val c = e.trimEnd { it in OPS }
        val n = "−?(\\d+\\.?\\d*|\\.\\d+)"
        if (!Regex("^$n%[+−]$n%([+×÷−]$n%?)*$").matches(c)) return ""
        var out = Regex("^−?[\\d.]+%").find(c)!!.value
        var low = false
        var pure = true
        var changed = false
        for (m in Regex("([+×÷−])(−?)(\\d+\\.?\\d*|\\.\\d+)(%?)").findAll(c)) {
            val lv = eval(c.substring(0, m.range.first))
            if (!fin(lv)) return ""
            val s = plain(plain(lv!!, 12).toDouble()).replace("-", "−")
            val (op, sign, digits, pc) = m.destructured
            val num = sign + digits
            if (op == "+" || op == "−") {
                if (pc.isNotEmpty() && pure) out += "$op$num%"
                else {
                    out += op + (if (pc.isNotEmpty()) "($s-এর $num%)" else num)
                    if (pc.isNotEmpty()) changed = true
                    pure = false
                }
                low = true
            } else {
                if (low) { out = "($out)"; low = false; changed = true }
                out += "$op$num$pc"
                if (pc.isEmpty()) pure = false
            }
        }
        return if (!changed || out.length > 160) "" else out
    }

    private fun noteShop(e: String, v: Double): String {
        val first = pctFirstShop(e)
        if (first.isNotEmpty()) return first
        val base = pctShop(e, v)
        val vo = evalNormal(e, legacy = true)
        if (fin(vo) && fin(v) && Math.abs(vo!! - v) <= 1e-9 * maxOf(1.0, Math.abs(vo), Math.abs(v))) return base
        val core = e.trimEnd { it in OPS }
        val src = if (base.isNotEmpty()) base.trimEnd { it in OPS } else if ('%' in core) "" else core
        if (src.isEmpty()) return base
        val w = wrapLow(src)
        return if (w != src) w else base
    }

    /** মোড বদলালে চলতি হিসাব মুছে যায়, মেমরি থাকে */
    fun clearForMode() {
        expr = ""; lastExpr = ""; done = false; isErr = false; pnote = ""; hqv = null; otherMode = false
    }

    private fun noteNormal(e: String, value: Double): String {
        val rx = Regex("(?<=[\\d)])([+−])(\\d+\\.?\\d*|\\.\\d+)%")
        if (!rx.containsMatchIn(e)) return ""
        var d = e
        var g = 0
        while (true) {
            val m = rx.find(d) ?: break
            if (g++ >= 30) break
            val rest = d.substring(m.range.last + 1)
            var op = m.groupValues[1]
            val pct = m.groupValues[2].toDouble()
            if (Regex("^[×÷]−?[\\d.]").containsMatchIn(rest)) {
                val ds = if (pct.isInfinite()) return "" else jsNum(pct / 100)
                d = d.substring(0, m.range.first) + op + ds + rest
                continue
            }
            val st = grpStart(d, m.range.first)
            val l = d.substring(st, m.range.first)
            val lv = eval(l)
            if (lv == null || lv.isNaN() || lv.isInfinite()) return ""
            val raw = lv * pct / 100
            if (raw.isNaN() || raw.isInfinite()) return ""
            var amt = plain(raw, 12).toDouble()
            if (amt < 0) { amt = -amt; op = if (op == "+") "−" else "+" }
            val seg = l + op + jsNum(amt)
            val wrap = rest.startsWith("×") || rest.startsWith("÷")
            d = d.substring(0, st) + (if (wrap) "($seg)" else seg) + rest
        }
        val v2 = eval(d)
        if (v2 == null || v2.isNaN() || v2.isInfinite() || Math.abs(v2 - value) > Math.abs(value) * 1e-9 + 1e-12) return ""
        return d
    }

    /* ---------- পর্দা ---------- */
    data class Screen(val mem: String, val sub: String, val main: String, val note: String, val more: Boolean = false)

    fun screen(): Screen {
        hqv = hqv?.filter { tokValid(expr, it) }?.ifEmpty { null }
        val mem = if (memory != 0.0) "m " + fmtVal(memory) else ""
        val sub: String
        val main: String
        if (isErr) {
            sub = fmtExpr(lastExpr); main = "ত্রুটি"
        } else if (done) {
            sub = if (lastExpr.isNotEmpty()) fmtExpr(lastExpr) + " =" else ""
            main = fmtVal(expr.replaceFirst("−", "-").toDoubleOrNull() ?: Double.NaN)
        } else {
            sub = if (expr.isEmpty()) "" else fmtExpr(expr)
            main = when {
                expr.isEmpty() -> "0"
                Regex("^\\d*\\.?\\d*$").matches(expr) -> fmtNum(expr)
                else -> {
                    // দোকান মোডে লেখার সময় শেষ সংখ্যাটা বড় করে দেখায়
                    val tail = if (Cfg.shop) Regex("(?:^|[+×÷−])(−)?(\\d+\\.?\\d*|\\.\\d*)$").find(expr) else null
                    if (tail != null) tail.groupValues[1] + fmtNum(tail.groupValues[2])
                    else eval(expr)?.let { fmtVal(it) } ?: "0"
                }
            }
        }
        var note = ""
        if (done && !isErr && pnote.isNotEmpty() && expr == pnoteRes) {
            val v = expr.replaceFirst("−", "-").toDoubleOrNull() ?: Double.NaN
            note = "নোট: " + fmtExpr(pnote) + " = " + fmtVal(v)
        } else if (!done && !isErr && Regex("%[+×÷−]*$").containsMatchIn(expr)) {
            val lv = eval(expr)
            if (lv != null && !lv.isNaN() && !lv.isInfinite()) {
                val nd = noteFor(expr, lv)
                if (nd.isNotEmpty()) note = "নোট: " + fmtExpr(nd.trimEnd { it in OPS }) + " = " + fmtVal(lv)
            }
        }
        // শুধু দেখানোর জন্য: পর্দার সংখ্যাটা আসল মানের সমান না হলে (যেমন ১০÷৩) শেষে "…" বসে
        val at = if (expr.startsWith("−")) 1 else 0
        val more = done && !isErr && hqv?.any { t ->
            val shownQ = if (t.at == at && t.s == expr.removePrefix("−")) Q.lit(t.s) else null
            shownQ != null && (shownQ.n != t.a.abs().n || shownQ.d != t.a.abs().d)
        } == true
        return Screen(mem, sub, main, note, more)
    }

    /* ---------- বোতাম ---------- */
    private fun lastNum() = Regex("\\d+\\.?\\d*$|\\.\\d*$").find(expr)?.value
    private fun hasOp(s: String) = s.removePrefix("−").any { it in OPS || it == '%' }
    private fun endsOp(s: String) = s.isNotEmpty() && s.last() in OPS

    /** "=" বা m+/m- এর পরে ফল বসানো */
    private fun finish(result: String, q: Q, note: String) {
        expr = result.replaceFirst("-", "−")
        done = true
        pnote = note
        pnoteRes = expr
        hqv = setHid(expr, q)
        if (lastExpr.isNotEmpty()) {
            onHistory(HistItem(System.currentTimeMillis(), lastExpr, expr, note.take(160), histQ(expr, q)))
        }
    }

    /* ---------- ইতিহাস ---------- */
    private fun histQ(r: String, q: Q): String {
        if (q.nan) return ""
        val neg = r.startsWith("−")
        val s = if (neg) r.substring(1) else r
        if (!Regex("^\\d+\\.?\\d*$").matches(s)) return ""
        val c = q.cap()
        if ((c.n.signum() < 0) != neg && c.n.signum() != 0) return ""
        val a = c.abs()
        if (a.toNum() != s.toDouble()) return ""
        val lit = Q.lit(s)
        if (lit != null && lit.n == a.n && lit.d == a.d) return ""
        return c.toString()
    }

    private fun histTok(it: HistItem): List<Tok>? {
        val q = Q.parse(it.q) ?: return null
        val neg = it.r.startsWith("−")
        val s = if (neg) it.r.substring(1) else it.r
        if (!Regex("^\\d+\\.?\\d*$").matches(s)) return null
        if ((q.n.signum() < 0) != neg && q.n.signum() != 0) return null
        val a = q.abs()
        if (a.toNum() != s.toDouble()) return null
        return listOf(Tok(s, if (neg) 1 else 0, a))
    }

    /** তালিকার পুরোনো হিসাব আবার পর্দায় আনা */
    fun use(it: HistItem) {
        lastExpr = it.e
        lastTok = null
        otherMode = HistMode.isShop(it.t) != Cfg.shop
        expr = it.r
        hqv = histTok(it)
        done = true
        isErr = false
        // সেভ করা নোটও ফিরে আসে; ১৬০ অক্ষরে কাটা পড়া নোট আনা হয় না
        pnote = if (it.n.length < 160) it.n else ""
        pnoteRes = expr
    }

    fun press(k: String) {
        pnote = ""
        val isOp = k.length == 1 && k[0] in OPS
        val isDigit = k.length == 1 && k[0] in '0'..'9'
        if (isErr) { isErr = false; expr = ""; lastExpr = ""; done = false; hqv = null }
        /* ফলের পর ⌫ চাপলে আগের হিসাব ফিরে আসে */
        val whole = Regex("^−*(\\d+\\.?\\d*|\\.\\d*)%?([+×÷−]−*(\\d+\\.?\\d*|\\.\\d*)%?)*([+×÷−]−*)?$")
        if (done && k == "back" && otherMode && whole.matches(lastExpr)) {
            toast(if (Cfg.shop) "এটি সাধারণ মোডের হিসাব" else "এটি দোকান মোডের হিসাব")
            return
        }
        if (done && k == "back" && whole.matches(lastExpr)) {
            expr = lastExpr
            val lt = lastTok
            hqv = if (lt != null && lt.first == lastExpr && lt.second.isNotEmpty()) lt.second else null
            done = false
            return
        }
        if (done && k == "=") return
        otherMode = false
        if (done) {
            if (isDigit || k == "." || k == "mr") { expr = ""; hqv = null }
            done = false
        }
        if ((isDigit || k == ".") && expr.endsWith("%")) toast("আগে + − × ÷ চাপুন")
        when {
            isDigit -> if (!expr.endsWith("%")) {
                val l = lastNum()
                if (l == "0") expr = expr.dropLast(1) + k
                else if (l == null || l.replaceFirst(".", "").length < MAXD) expr += k
            }
            k == "." -> if (!expr.endsWith("%")) {
                val l = lastNum()
                if (l == null || !l.contains(".")) expr += if (l == null) "0." else "."
            }
            isOp -> {
                if (expr.isEmpty()) { if (k == "−") expr = "−" }
                else if (Regex("[+×÷]−$").containsMatchIn(expr)) {
                    if (k != "−" && expr.length > 2) expr = expr.dropLast(2) + k
                } else if (endsOp(expr)) {
                    if (k == "−" && expr.last() != '−') expr += k
                    else if (expr.length > 1 || k == "−") expr = expr.dropLast(1) + k
                } else expr += k
            }
            k == "%" -> if (expr.isNotEmpty() && expr.last() in '0'..'9') expr += "%"
            k == "C" -> { expr = ""; lastExpr = ""; isErr = false; hqv = null }
            k == "back" -> expr = expr.dropLast(1)
            k == "=" -> equalsKey()
            k == "mc" -> { memory = 0.0; memQ = null }
            k == "m+" || k == "m-" -> memoryAdd(k == "m+")
            k == "mr" -> recall()
        }
    }

    private fun equalsKey() {
        if (endsOp(expr)) {
            val c = expr.trimEnd { it in OPS }
            if (c.isNotEmpty()) {
                if (!hasOp(c)) { toast("সংখ্যা দিন"); return }
                expr = c
            }
        }
        val v = eval(expr) ?: return
        val q = lastQ
        if (endsOp(expr) || !hasOp(expr)) return
        lastExpr = expr
        lastTok = Pair(expr, validToks(expr))
        if (v.isNaN() || v.isInfinite()) { expr = ""; isErr = true; done = true }
        else finish(plain(v), q, noteFor(lastExpr, v))
    }

    private fun memBase(): Q {
        val m = memQ
        if (m != null && m.toNum() == memory) return m
        if (memory == 0.0) return Q.ZERO
        val l = Q.lit(plain(Math.abs(memory))) ?: return Q.ZERO
        return if (memory < 0) -l else l
    }

    private fun memoryAdd(add: Boolean) {
        if (expr.isEmpty()) return
        val v = eval(expr) ?: return
        if (v.isNaN() || v.isInfinite()) return
        val q = lastQ
        val mq = (if (add) memBase() + q else memBase() - q).cap()
        val mn = mq.toNum()
        if (mn.isNaN() || mn.isInfinite()) return
        memory = mn
        memQ = mq
        if (!done) {
            expr = expr.trimEnd { it in OPS }.ifEmpty { expr }
            var note = ""
            if (hasOp(expr)) {
                lastExpr = expr
                lastTok = Pair(expr, validToks(expr))
                note = noteFor(expr, v)
            } else lastExpr = ""
            finish(plain(v), q, note)
        }
    }

    private fun recall() {
        val s = plain(Math.abs(memory))
        Regex("\\d+\\.?\\d*%?$|\\.\\d*$").find(expr)?.let { expr = expr.substring(0, it.range.first) }
        val at = expr.length + if (memory < 0) 1 else 0
        expr += if (memory < 0) "−$s" else s
        val m = memQ
        if (memory != 0.0 && m != null && m.toNum() == memory) {
            hqv = (hqv ?: emptyList()).filter { it.at != at && tokValid(expr, it) } + Tok(s, at, m.abs())
        }
    }

    fun paste(text: String) {
        val bn = "০১২৩৪৫৬৭৮৯"
        val s = text.map { if (it in bn) '0' + bn.indexOf(it) else it }.joinToString("")
            .replace(",", "").replace('−', '-')
        val m = Regex("-?\\d+\\.?\\d*|-?\\.\\d+").find(s)
        if (m == null) { toast("সংখ্যা পাওয়া যায়নি"); return }
        var n = m.value
        val neg = n.startsWith("-")
        if (neg) n = n.substring(1)
        if (n.startsWith(".")) n = "0$n"
        if (Regex("^e[+-]?\\d", RegexOption.IGNORE_CASE).containsMatchIn(s.substring(m.range.last + 1)) ||
            n.replaceFirst(".", "").length > MAXD) { toast("সংখ্যা অনেক বড়"); return }
        if (isErr) { isErr = false; expr = ""; lastExpr = ""; done = false; hqv = null }
        if (done) { expr = ""; hqv = null; done = false }
        Regex("\\d+\\.?\\d*%?$|\\.\\d*$").find(expr)?.let { expr = expr.substring(0, it.range.first) }
        if (neg) {
            if (Regex("[+×÷]−$").containsMatchIn(expr)) expr = expr.dropLast(1)
            else if (expr == "−") expr = ""
            else if (expr.endsWith("−")) expr = expr.dropLast(1) + "+"
            else n = "−$n"
        }
        expr += n
        toast("পেস্ট হয়েছে")
    }

    /* ---------- সেভ ও ফিরিয়ে আনা ---------- */
    private fun toks(l: List<Tok>?) = (l ?: emptyList()).joinToString(";") { "${it.s},${it.at},${it.a}" }
    private fun untoks(s: String): List<Tok> = s.split(";").mapNotNull {
        val p = it.split(",")
        if (p.size != 3) null else {
            val q = Q.parse(p[2])
            val at = p[1].toIntOrNull()
            if (q == null || at == null) null else Tok(p[0], at, q)
        }
    }

    fun save(): String = listOf(
        expr, lastExpr, done.toString(), isErr.toString(), toks(hqv),
        lastTok?.first ?: "", toks(lastTok?.second), pnote, pnoteRes,
        memory.toString(), memQ?.toString() ?: ""
    ).joinToString("\n")

    fun restore(data: String) {
        val p = data.split("\n")
        if (p.size != 11) return
        expr = p[0]; lastExpr = p[1]; done = p[2] == "true"; isErr = p[3] == "true"
        hqv = untoks(p[4]).ifEmpty { null }
        lastTok = if (p[5].isEmpty()) null else Pair(p[5], untoks(p[6]))
        pnote = p[7]; pnoteRes = p[8]
        memory = p[9].toDoubleOrNull() ?: 0.0
        memQ = Q.parse(p[10])
    }
}
