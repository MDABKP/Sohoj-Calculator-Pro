package com.mycalc.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color

/** সেটিংসের মান। ডিফল্ট পুরোনো অ্যাপের মতো */
object Cfg {
    private var prefs: SharedPreferences? = null
    var snd by mutableStateOf(true)
    var st by mutableStateOf("tick")
    var vol by mutableStateOf(60)
    var vib by mutableStateOf(true)
    var flash by mutableStateOf(true)
    var rpe by mutableStateOf(true)
    var rpb by mutableStateOf(false)
    var mk by mutableStateOf("normal")
    var cg by mutableStateOf("lakh")
    var shop by mutableStateOf(false)
    /** নোট দেখানো হবে কিনা; নোট সবসময়ই সেভ হয় */
    var showNote by mutableStateOf(true)
    var ia by mutableStateOf("logo")
    private var accents by mutableStateOf(emptyMap<String, Long>())

    val speed: Float get() = when (mk) { "fast" -> .6f; "slow" -> 1.6f; else -> 1f }
    fun ms(base: Int) = (base * speed).toInt()

    fun accent(theme: String): Color? = accents[theme]?.let { Color(it) }
    fun setAccent(theme: String, value: Long) {
        accents = accents + (theme to value)
        prefs?.edit()?.putLong("acc_$theme", value)?.apply()
    }

    fun load(context: Context) {
        val p = context.getSharedPreferences("cfg", Context.MODE_PRIVATE)
        prefs = p
        snd = p.getBoolean("snd", true)
        st = p.getString("st", "tick") ?: "tick"
        vol = p.getInt("vol", 60)
        vib = p.getBoolean("vib", true)
        flash = p.getBoolean("flash", true)
        rpe = p.getBoolean("rpe", true)
        rpb = p.getBoolean("rpb", false)
        mk = p.getString("mk", "normal") ?: "normal"
        cg = p.getString("cg", "lakh") ?: "lakh"
        shop = p.getBoolean("shop", false)
        showNote = p.getBoolean("showNote", true)
        ia = p.getString("ia", "logo") ?: "logo"
        accents = THEMES.filter { p.contains("acc_" + it.id) }.associate { it.id to p.getLong("acc_" + it.id, 0) }
    }

    fun save() {
        prefs?.edit()?.putBoolean("snd", snd)?.putString("st", st)?.putInt("vol", vol)?.putBoolean("vib", vib)
            ?.putBoolean("flash", flash)?.putBoolean("rpe", rpe)?.putBoolean("rpb", rpb)
            ?.putString("mk", mk)?.putString("cg", cg)?.putString("ia", ia)?.putBoolean("shop", shop)?.putBoolean("showNote", showNote)?.apply()
    }

    fun reset() {
        prefs?.edit()?.clear()?.apply()
        snd = true; st = "tick"; vol = 60; vib = true; flash = true
        rpe = true; rpb = false; showNote = true; mk = "normal"; cg = "lakh"; ia = "logo"; shop = false
        accents = emptyMap()
        Theme.choose("cmix")
        Lang.setBnNumbers(false)
    }
}
