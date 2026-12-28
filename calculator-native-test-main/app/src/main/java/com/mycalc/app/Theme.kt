package com.mycalc.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor

/** রঙিন বোতামের দুই রং ও লেখার রং */
class KeyColor(val from: Long, val to: Long, val text: Long)

class Palette(
    val id: String, val label: String, val light: Boolean,
    val bg: Color, val panel: Color, val key: Color, val txt: Color, val dim: Color,
    val memory: Color, val line: Color, val entry: Color, val acc: Color,
    val swatch: List<Color>, val keys: Map<String, KeyColor>
)

// রংগুলো পুরোনো অ্যাপের CSS থেকে নেওয়া
val THEMES = listOf(
    Palette(
        "dark", "ডার্ক", false, Color(0xFF1B1C1F), Color(0xFF2B2C30), Color(0xFF3A3B40), Color(0xFFF4F4F4),
        Color(0xFF9A9BA0), Color(0xFF313236), Color(0xFF3D3E43), Color(0xFF393A3F), Color(0xFFF5900A),
        listOf(Color(0xFF1B1C1F), Color(0xFF3A3B40), Color(0xFFF5900A)),
        emptyMap()
    ),
    Palette(
        "light", "লাইট", true, Color(0xFFECEEF2), Color(0xFFFFFFFF), Color(0xFFFFFFFF), Color(0xFF17181B),
        Color(0xFF6B6D74), Color(0xFFE3E5EA), Color(0xFFD6D8DE), Color(0xFFFFFFFF), Color(0xFFF5900A),
        listOf(Color(0xFFECEEF2), Color(0xFFFFFFFF), Color(0xFFF5900A)),
        emptyMap()
    ),
    Palette(
        "amoled", "AMOLED", false, Color(0xFF000000), Color(0xFF161618), Color(0xFF27272A), Color(0xFFFFFFFF),
        Color(0xFF8E8E93), Color(0xFF1D1D20), Color(0xFF2A2A2E), Color(0xFF26262A), Color(0xFFF5900A),
        listOf(Color(0xFF000000), Color(0xFF27272A), Color(0xFFF5900A)),
        emptyMap()
    ),
    Palette(
        "midnight", "গভীর নীল", false, Color(0xFF0D1426), Color(0xFF141D36), Color(0xFF243360), Color(0xFFEAF1FF),
        Color(0xFF8D9AC0), Color(0xFF18213B), Color(0xFF27345A), Color(0xFF1F2B4A), Color(0xFF3A9BFF),
        listOf(Color(0xFF0D1426), Color(0xFF243360), Color(0xFF3A9BFF)),
        emptyMap()
    ),
    Palette(
        "cream", "ক্রিম", true, Color(0xFFF3ECDF), Color(0xFFFFFAF0), Color(0xFFFFFAF0), Color(0xFF3B3226),
        Color(0xFF8A7D68), Color(0xFFE9DFCC), Color(0xFFD9CDB5), Color(0xFFFFFAF0), Color(0xFFD9731A),
        listOf(Color(0xFFF3ECDF), Color(0xFFFFFAF0), Color(0xFFD9731A)),
        emptyMap()
    ),
    Palette(
        "cmix", "মিশ্র", false, Color(0xFF14151A), Color(0xFF1B1C22), Color(0xFF33343A), Color(0xFFFFFFFF),
        Color(0xFF8E90A0), Color(0xFF1F2026), Color(0xFF2E2F36), Color(0xFF2A2C36), Color(0xFFF5900A),
        listOf(Color(0xFF14151A), Color(0xFF7A4DF0), Color(0xFF2A7DE8), Color(0xFF22B455), Color(0xFFF5700A)),
        mapOf(
            "mc" to KeyColor(0xFF4FD8E8, 0xFF13A6C4, 0xFFFFFFFF),
            "m+" to KeyColor(0xFF4FD8E8, 0xFF13A6C4, 0xFFFFFFFF),
            "m-" to KeyColor(0xFF4FD8E8, 0xFF13A6C4, 0xFFFFFFFF),
            "mr" to KeyColor(0xFF4FD8E8, 0xFF13A6C4, 0xFFFFFFFF),
            "C" to KeyColor(0xFFFF8A78, 0xFFE8432E, 0xFFFFFFFF),
            "back" to KeyColor(0xFFA7ACB8, 0xFF6B707C, 0xFFFFFFFF),
            "÷" to KeyColor(0xFFB28BFF, 0xFF7A4DF0, 0xFFFFFFFF),
            "×" to KeyColor(0xFF5CB0FF, 0xFF2A7DE8, 0xFFFFFFFF),
            "−" to KeyColor(0xFF5FE08A, 0xFF22B455, 0xFFFFFFFF),
            "+" to KeyColor(0xFFFFA24A, 0xFFF5700A, 0xFFFFFFFF),
            "=" to KeyColor(0xFFFFA24A, 0xFFE84A8A, 0xFFFFFFFF)
        )
    ),
    Palette(
        "cfull", "রঙিন", false, Color(0xFF14151A), Color(0xFF1B1C22), Color(0xFF33343A), Color(0xFFFFFFFF),
        Color(0xFF8E90A0), Color(0xFF1F2026), Color(0xFF2E2F36), Color(0xFF2C2A3B), Color(0xFFF5900A),
        listOf(Color(0xFFE84A8A), Color(0xFFF5700A), Color(0xFFF0A500), Color(0xFF22B455), Color(0xFF13A6C4), Color(0xFF2A7DE8), Color(0xFF7A4DF0)),
        mapOf(
            "mc" to KeyColor(0xFFA7ACB8, 0xFF6B707C, 0xFFFFFFFF),
            "m+" to KeyColor(0xFFA7ACB8, 0xFF6B707C, 0xFFFFFFFF),
            "m-" to KeyColor(0xFFA7ACB8, 0xFF6B707C, 0xFFFFFFFF),
            "mr" to KeyColor(0xFFA7ACB8, 0xFF6B707C, 0xFFFFFFFF),
            "7" to KeyColor(0xFF5CB0FF, 0xFF2A7DE8, 0xFFFFFFFF),
            "8" to KeyColor(0xFF4FD8E8, 0xFF13A6C4, 0xFFFFFFFF),
            "9" to KeyColor(0xFF5FE08A, 0xFF22B455, 0xFFFFFFFF),
            "4" to KeyColor(0xFF7D8BFF, 0xFF4A52E0, 0xFFFFFFFF),
            "5" to KeyColor(0xFF5CB0FF, 0xFF2A7DE8, 0xFFFFFFFF),
            "6" to KeyColor(0xFF4FD8E8, 0xFF13A6C4, 0xFFFFFFFF),
            "1" to KeyColor(0xFF5FE08A, 0xFF22B455, 0xFFFFFFFF),
            "2" to KeyColor(0xFF7D8BFF, 0xFF4A52E0, 0xFFFFFFFF),
            "3" to KeyColor(0xFF5CB0FF, 0xFF2A7DE8, 0xFFFFFFFF),
            "0" to KeyColor(0xFF4FD8E8, 0xFF13A6C4, 0xFFFFFFFF),
            "." to KeyColor(0xFFA7ACB8, 0xFF6B707C, 0xFFFFFFFF),
            "%" to KeyColor(0xFFB28BFF, 0xFF7A4DF0, 0xFFFFFFFF),
            "C" to KeyColor(0xFFFF8A78, 0xFFE8432E, 0xFFFFFFFF),
            "back" to KeyColor(0xFFFF7AB0, 0xFFE84A8A, 0xFFFFFFFF),
            "÷" to KeyColor(0xFFB28BFF, 0xFF7A4DF0, 0xFFFFFFFF),
            "×" to KeyColor(0xFF7D8BFF, 0xFF4A52E0, 0xFFFFFFFF),
            "−" to KeyColor(0xFFFFD75E, 0xFFF0A500, 0xFFFFFFFF),
            "+" to KeyColor(0xFFFFA24A, 0xFFF5700A, 0xFFFFFFFF),
            "=" to KeyColor(0xFF5FE08A, 0xFF22B455, 0xFFFFFFFF)
        )
    ),
    Palette(
        "cpastel", "পেস্টেল", true, Color(0xFFF4F1FA), Color(0xFFFFFFFF), Color(0xFFFFFFFF), Color(0xFF3B3550),
        Color(0xFF8A84A3), Color(0xFFEBE6F6), Color(0xFFDDD6EE), Color(0xFFFFFFFF), Color(0xFFE84A8A),
        listOf(Color(0xFFF4F1FA), Color(0xFFC9B3FF), Color(0xFFAED2FF), Color(0xFFA9EBC0), Color(0xFFFFB6D2)),
        mapOf(
            "mc" to KeyColor(0xFFD2F5FA, 0xFFA3E6F0, 0xFF3B3550),
            "m+" to KeyColor(0xFFD2F5FA, 0xFFA3E6F0, 0xFF3B3550),
            "m-" to KeyColor(0xFFD2F5FA, 0xFFA3E6F0, 0xFF3B3550),
            "mr" to KeyColor(0xFFD2F5FA, 0xFFA3E6F0, 0xFF3B3550),
            "C" to KeyColor(0xFFFFD9D3, 0xFFFFB4A8, 0xFF3B3550),
            "back" to KeyColor(0xFFFFDBE9, 0xFFFFB6D2, 0xFF3B3550),
            "÷" to KeyColor(0xFFE5D9FF, 0xFFC9B3FF, 0xFF3B3550),
            "×" to KeyColor(0xFFD6E9FF, 0xFFAED2FF, 0xFF3B3550),
            "−" to KeyColor(0xFFD5F6E0, 0xFFA9EBC0, 0xFF3B3550),
            "+" to KeyColor(0xFFFFE3C2, 0xFFFFC78F, 0xFF3B3550),
            "=" to KeyColor(0xFFFFDBE9, 0xFFFFB6D2, 0xFF3B3550)
        )
    ),
    Palette(
        "cmixl", "মিশ্র হালকা", true, Color(0xFFE9EEF7), Color(0xFFFFF1E0), Color(0xFFFFFFFF), Color(0xFF2E3340),
        Color(0xFF7A8194), Color(0xFFF8F9FC), Color(0xFFCFD7E6), Color(0xFFFFFFFF), Color(0xFFF5900A),
        listOf(Color(0xFFE9EEF7), Color(0xFF7A4DF0), Color(0xFF2A7DE8), Color(0xFF22B455), Color(0xFFF5700A)),
        mapOf(
            "mc" to KeyColor(0xFF4FD8E8, 0xFF13A6C4, 0xFFFFFFFF),
            "m+" to KeyColor(0xFF4FD8E8, 0xFF13A6C4, 0xFFFFFFFF),
            "m-" to KeyColor(0xFF4FD8E8, 0xFF13A6C4, 0xFFFFFFFF),
            "mr" to KeyColor(0xFF4FD8E8, 0xFF13A6C4, 0xFFFFFFFF),
            "C" to KeyColor(0xFFFF8A78, 0xFFE8432E, 0xFFFFFFFF),
            "back" to KeyColor(0xFFA7ACB8, 0xFF6B707C, 0xFFFFFFFF),
            "÷" to KeyColor(0xFFB28BFF, 0xFF7A4DF0, 0xFFFFFFFF),
            "×" to KeyColor(0xFF5CB0FF, 0xFF2A7DE8, 0xFFFFFFFF),
            "−" to KeyColor(0xFF5FE08A, 0xFF22B455, 0xFFFFFFFF),
            "+" to KeyColor(0xFFFFA24A, 0xFFF5700A, 0xFFFFFFFF),
            "=" to KeyColor(0xFFFFA24A, 0xFFE84A8A, 0xFFFFFFFF)
        )
    ),
    Palette(
        "cfulll", "রঙিন হালকা", true, Color(0xFFF1ECFA), Color(0xFFE3F3FB), Color(0xFFFFFFFF), Color(0xFF2E3340),
        Color(0xFF7A8194), Color(0xFFFAF8FE), Color(0xFFD9D1EA), Color(0xFFFFFFFF), Color(0xFF9B6BFF),
        listOf(Color(0xFFF1ECFA), Color(0xFF2A7DE8), Color(0xFF22B455), Color(0xFFF0A500), Color(0xFFE84A8A)),
        mapOf(
            "mc" to KeyColor(0xFFA7ACB8, 0xFF6B707C, 0xFFFFFFFF),
            "m+" to KeyColor(0xFFA7ACB8, 0xFF6B707C, 0xFFFFFFFF),
            "m-" to KeyColor(0xFFA7ACB8, 0xFF6B707C, 0xFFFFFFFF),
            "mr" to KeyColor(0xFFA7ACB8, 0xFF6B707C, 0xFFFFFFFF),
            "7" to KeyColor(0xFF5CB0FF, 0xFF2A7DE8, 0xFFFFFFFF),
            "8" to KeyColor(0xFF4FD8E8, 0xFF13A6C4, 0xFFFFFFFF),
            "9" to KeyColor(0xFF5FE08A, 0xFF22B455, 0xFFFFFFFF),
            "4" to KeyColor(0xFF7D8BFF, 0xFF4A52E0, 0xFFFFFFFF),
            "5" to KeyColor(0xFF5CB0FF, 0xFF2A7DE8, 0xFFFFFFFF),
            "6" to KeyColor(0xFF4FD8E8, 0xFF13A6C4, 0xFFFFFFFF),
            "1" to KeyColor(0xFF5FE08A, 0xFF22B455, 0xFFFFFFFF),
            "2" to KeyColor(0xFF7D8BFF, 0xFF4A52E0, 0xFFFFFFFF),
            "3" to KeyColor(0xFF5CB0FF, 0xFF2A7DE8, 0xFFFFFFFF),
            "0" to KeyColor(0xFF4FD8E8, 0xFF13A6C4, 0xFFFFFFFF),
            "." to KeyColor(0xFFA7ACB8, 0xFF6B707C, 0xFFFFFFFF),
            "%" to KeyColor(0xFFB28BFF, 0xFF7A4DF0, 0xFFFFFFFF),
            "C" to KeyColor(0xFFFF8A78, 0xFFE8432E, 0xFFFFFFFF),
            "back" to KeyColor(0xFFFF7AB0, 0xFFE84A8A, 0xFFFFFFFF),
            "÷" to KeyColor(0xFFB28BFF, 0xFF7A4DF0, 0xFFFFFFFF),
            "×" to KeyColor(0xFF7D8BFF, 0xFF4A52E0, 0xFFFFFFFF),
            "−" to KeyColor(0xFFFFD75E, 0xFFF0A500, 0xFFFFFFFF),
            "+" to KeyColor(0xFFFFA24A, 0xFFF5700A, 0xFFFFFFFF),
            "=" to KeyColor(0xFF5FE08A, 0xFF22B455, 0xFFFFFFFF)
        )
    )
)

/** পুরোনো অ্যাপের CSS linear-gradient(135deg) এর মতো: লম্বা বোতামেও রং ৪৫ ডিগ্রিতে ঢলে */
private class CssGradient(private val colors: List<Color>) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val d = (size.width + size.height) / 4
        return LinearGradientShader(size.center - Offset(d, d), size.center + Offset(d, d), colors)
    }
}

object Theme {
    private var id by mutableStateOf("cmix")
    private var prefs: SharedPreferences? = null

    val p: Palette get() = THEMES.firstOrNull { it.id == id } ?: THEMES.first { it.id == "cmix" }

    /** ব্যবহারকারীর বেছে নেওয়া রং, না থাকলে থিমের রং */
    val acc: Color get() = Cfg.accent(p.id) ?: p.acc

    fun load(context: Context) {
        val saved = context.getSharedPreferences("theme", Context.MODE_PRIVATE)
        prefs = saved
        id = saved.getString("id", "cmix") ?: "cmix"
    }

    fun choose(value: String) {
        id = value
        prefs?.edit()?.putString("id", value)?.apply()
    }

    private fun digit(k: String) = k.length == 1 && (k[0].isDigit() || k == ".")

    fun keyBrush(k: String): Brush {
        val t = p
        t.keys[k]?.let { return CssGradient(listOf(Color(it.from), Color(it.to))) }
        if (t.keys.isEmpty()) {
            if (k == "=") return SolidColor(acc)
            if (k.startsWith("m")) return SolidColor(t.memory)
            // AMOLED, গভীর নীল, ক্রিম: অপারেটর বোতাম ভরাট রঙের
            if (k in listOf("÷", "×", "−", "+") && t.id in listOf("amoled", "midnight", "cream")) return SolidColor(acc)
        }
        return SolidColor(t.key)
    }

    fun keyText(k: String): Color {
        val t = p
        t.keys[k]?.let { return Color(it.text) }
        if (t.keys.isNotEmpty() || digit(k) || k == "%" || k == "back") return t.txt
        if (k == "=") return Color.White
        if (k.startsWith("m")) return t.dim
        return if (k != "C" && t.id in listOf("amoled", "midnight", "cream")) Color.White else acc
    }
}
