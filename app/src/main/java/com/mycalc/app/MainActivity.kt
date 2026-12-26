package com.mycalc.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val engine = Engine()
    private val prefs by lazy { getSharedPreferences("calc", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs.getString("cur", null)?.let { engine.restore(it) }
        engine.toast = { Toast.makeText(this, it, Toast.LENGTH_SHORT).show() }
        setContent {
            // ফোনের ফন্ট সাইজ যাই হোক, নকশা একই থাকবে
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, 1f)) {
                BackHandler { moveTaskToBack(true) }
                CalculatorScreen()
            }
        }
    }

    private fun save() = prefs.edit().putString("cur", engine.save()).apply()

    @Composable
    private fun CalculatorScreen() {
        var screen by remember { mutableStateOf(engine.screen()) }
        fun refresh() { screen = engine.screen(); save() }
        Box(Modifier.fillMaxSize().background(BG).systemBarsPadding(), Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 480.dp).fillMaxSize()) {
                Display(screen, Modifier.weight(0.4f)) { engine.paste(it); refresh() }
                Pad(Modifier.weight(0.6f)) { engine.press(it); refresh() }
            }
        }
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun Display(s: Engine.Screen, modifier: Modifier, onPaste: (String) -> Unit) {
        var menu by remember { mutableStateOf(false) }
        val clip = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        Column(
            modifier.fillMaxWidth()
                .background(PANEL, RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 16.dp)
        ) {
            Row(Modifier.height(36.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(44.dp)) // মেনু বোতামের জায়গা (পরের ধাপে)
                Text(s.mem, Modifier.weight(1f), color = DIM, fontSize = 22.sp, maxLines = 1)
                Text(
                    "সাধারণ মোড", color = DIM, fontSize = 10.sp, maxLines = 1,
                    modifier = Modifier.padding(end = 8.dp)
                        .border(1.dp, DIM.copy(alpha = .45f), RoundedCornerShape(50))
                        .padding(horizontal = 6.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            Line(s.sub, 30f, 30f, DIM, FontWeight.Normal, Modifier.height(48.dp))
            Box {
                Line(
                    s.main, 76f, 36f, Color.White, FontWeight.Medium,
                    Modifier.padding(top = 6.dp).height(87.dp).combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                        onLongClick = { menu = true }
                    )
                )
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(text = { Text("কপি") }, onClick = {
                        menu = false
                        if (s.main == "ত্রুটি") engine.toast("কপি করার মতো ফলাফল নেই")
                        else {
                            val t = s.main.replace(",", "").replaceFirst("−", "-")
                            clip.setPrimaryClip(ClipData.newPlainText("result", t))
                            engine.toast("কপি হয়েছে")
                        }
                    })
                    DropdownMenuItem(text = { Text("পেস্ট") }, onClick = {
                        menu = false
                        val t = clip.primaryClip?.getItemAt(0)?.coerceToText(this@MainActivity)
                        onPaste(t?.toString() ?: "")
                    })
                }
            }
            // নোট নিচের ফাঁকা জায়গায় বসে, তাই বাকি লেখা সরে না
            Box(Modifier.fillMaxWidth().height(0.dp).wrapContentHeight(Alignment.Top, unbounded = true)) {
                if (s.note.isNotEmpty()) Line(s.note, 13f, 11f, DIM, FontWeight.Normal, Modifier)
            }
        }
    }

    /** এক লাইনের লেখা, ডানে সাঁটা: না আঁটলে ছোট হয়, তারপরও না আঁটলে সরানো যায় */
    @Composable
    private fun Line(text: String, max: Float, min: Float, color: Color, weight: FontWeight, modifier: Modifier) {
        BoxWithConstraints(modifier.fillMaxWidth(), Alignment.CenterEnd) {
            val measurer = rememberTextMeasurer()
            val width = constraints.maxWidth
            val fullWidth = maxWidth
            fun style(size: Float) = TextStyle(color = color, fontSize = size.sp, fontWeight = weight)
            var size = max
            while (size > min && measurer.measure(text, style(size), softWrap = false).size.width > width) size -= 1f
            val scroll = rememberScrollState()
            LaunchedEffect(text, scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
            Box(Modifier.fillMaxWidth().horizontalScroll(scroll)) {
                Box(Modifier.widthIn(min = fullWidth), Alignment.CenterEnd) {
                    Text(text, style = style(size), maxLines = 1, softWrap = false)
                }
            }
        }
    }

    @Composable
    private fun Pad(modifier: Modifier, press: (String) -> Unit) {
        val gap = 9.dp
        Column(
            modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            @Composable
            fun ColumnScope.keys(vararg k: String) =
                Row(Modifier.weight(1f).fillMaxWidth(), Arrangement.spacedBy(gap)) {
                    k.forEach { Key(it, Modifier.weight(1f).fillMaxHeight(), press) }
                }
            keys("mc", "m+", "m-", "mr")
            keys("C", "÷", "×", "back")
            keys("7", "8", "9", "−")
            // নিচের তিন সারি: + বোতাম দুই সারি জুড়ে
            Row(Modifier.weight(2f).fillMaxWidth(), Arrangement.spacedBy(gap)) {
                Column(Modifier.weight(3f), Arrangement.spacedBy(gap)) {
                    listOf(listOf("4", "5", "6"), listOf("1", "2", "3")).forEach { r ->
                        Row(Modifier.weight(1f), Arrangement.spacedBy(gap)) {
                            r.forEach { Key(it, Modifier.weight(1f).fillMaxHeight(), press) }
                        }
                    }
                }
                Key("+", Modifier.weight(1f).fillMaxHeight(), press)
            }
            keys("%", "0", ".", "=")
        }
    }

    @Composable
    private fun Key(k: String, modifier: Modifier, press: (String) -> Unit) {
        val view = LocalView.current
        val scope = rememberCoroutineScope()
        val current by rememberUpdatedState(press)
        var pressed by remember { mutableStateOf(false) }
        val scale by animateFloatAsState(if (pressed) .9f else 1f, label = "key")
        fun tap() {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            current(k)
        }
        val brush = if (pressed) SolidColor(ACC) else gradient(k) ?: SolidColor(KEY)
        Box(
            modifier.scale(scale).background(brush, RoundedCornerShape(16.dp))
                .semantics { role = Role.Button; onClick { tap(); true } }
                .pointerInput(k) {
                    awaitEachGesture {
                        awaitFirstDown()
                        pressed = true
                        tap() // আগের অ্যাপের মতো আঙুল ছোঁয়ামাত্র
                        waitForUpOrCancellation()
                        scope.launch { delay(100); pressed = false }
                    }
                },
            Alignment.Center
        ) {
            Text(if (k == "back") "⌫" else k, color = Color.White, fontSize = if (k.startsWith("m")) 28.sp else 34.sp)
        }
    }
}

private val BG = Color(0xFF14151A)
private val PANEL = Color(0xFF1B1C22)
private val KEY = Color(0xFF33343A)
private val DIM = Color(0xFF8E90A0)
private val ACC = Color(0xFFF5900A)

/** "cmix" থিমের রঙিন বোতাম */
private fun gradient(k: String): Brush? {
    val (a, b) = when (k) {
        "mc", "m+", "m-", "mr" -> 0xFF4FD8E8 to 0xFF13A6C4
        "C" -> 0xFFFF8A78 to 0xFFE8432E
        "back" -> 0xFFA7ACB8 to 0xFF6B707C
        "÷" -> 0xFFB28BFF to 0xFF7A4DF0
        "×" -> 0xFF5CB0FF to 0xFF2A7DE8
        "−" -> 0xFF5FE08A to 0xFF22B455
        "+" -> 0xFFFFA24A to 0xFFF5700A
        "=" -> 0xFFFFA24A to 0xFFE84A8A
        else -> return null
    }
    return Brush.linearGradient(listOf(Color(a), Color(b)))
}
