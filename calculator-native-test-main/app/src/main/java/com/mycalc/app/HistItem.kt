package com.mycalc.app

/** আগের একটি হিসাব। প্রতিটি আলাদা বস্তু (একই হিসাব দুবার থাকলেও)। */
class HistItem(val t: Long, val e: String, val r: String, val n: String, val q: String, val x: String = "", val u: String = "") {
    val value: Double get() = r.replaceFirst("−", "-").toDoubleOrNull() ?: Double.NaN

    companion object {
        const val MAX = 200
        fun encode(list: List<HistItem>) =
            list.joinToString("\n") { "${it.t}\t${it.e}\t${it.r}\t${it.n}\t${it.q}\t${it.x}\t${it.u}" }
        fun decode(s: String): List<HistItem> = s.split("\n").mapNotNull {
            val p = it.split("\t")
            val t = p[0].toLongOrNull()
            // আগের ভার্সনের ৫ ঘরের হিসাবও পড়া হয়
            if ((p.size != 5 && p.size != 7) || t == null) null
            else HistItem(t, p[1], p[2], p[3], p[4], p.getOrElse(5) { "" }, p.getOrElse(6) { "" })
        }
    }
}
