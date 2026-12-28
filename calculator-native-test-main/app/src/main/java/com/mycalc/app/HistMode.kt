package com.mycalc.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.*

/** হিস্টোরির কোন হিসাব দোকান মোডের: সময় (t) দিয়ে চেনা হয়। তালিকায় না থাকলে সাধারণ মোড। */
object HistMode {
    private var prefs: SharedPreferences? = null
    private var shop by mutableStateOf(emptySet<String>())

    fun load(context: Context) {
        val p = context.getSharedPreferences("histmode", Context.MODE_PRIVATE)
        prefs = p
        shop = p.getStringSet("shop", emptySet())?.toSet() ?: emptySet()
    }

    fun record(t: Long) {
        if (!Cfg.shop) return
        shop = (shop + t.toString()).sortedBy { it.toLong() }.takeLast(1000).toSet()
        prefs?.edit()?.putStringSet("shop", shop)?.apply()
    }

    fun isShop(t: Long) = t.toString() in shop
}
