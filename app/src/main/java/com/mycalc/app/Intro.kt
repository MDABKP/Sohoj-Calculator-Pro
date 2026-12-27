package com.mycalc.app

import android.graphics.BitmapFactory
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** স্টার্টআপ অ্যানিমেশন: সময় ও বাঁকগুলো পুরোনো CSS থেকে নেওয়া */
object Intro {
    private const val END = 2000f
    var mode = "off"
        private set
    private var t by mutableStateOf(END)
    val running by derivedStateOf { t < END }

    fun start(value: String) { mode = value; t = if (value == "off") END else 0f }

    // কি-গুলোর আনুমানিক জায়গা (কলাম, সারি)
    private val keys = listOf("mc", "m+", "m-", "mr", "C", "÷", "×", "back", "7", "8", "9", "−",
        "4", "5", "6", "+", "1", "2", "3", "%", "0", ".", "=")
    private val at: Map<String, Offset> = keys.associateWith { k ->
        if (k == "+") Offset(3f, 3.5f) else {
            val i = keys.indexOf(k).let { if (it > 15) it + (if (it > 18) 1 else 0) else it }
            Offset((i % 4).toFloat(), (i / 4).toFloat())
        }
    }
    private fun rank(score: (Offset) -> Float) = keys.sortedBy { score(at.getValue(it)) }.withIndex().associate { it.value to it.index }
    private val bloomOrder = rank { hypot((it.x - 1.5f) * 90f, (it.y - 2.5f) * 75f * .8f) }
    private val morphOrder = rank { it.x * 90f + it.y * 75f * .9f }
    private val keyOrder = keys.shuffled().withIndex().associate { it.value to it.index }
    private class Fly(val x: Float, val y: Float, val r: Float)
    private val fly = keys.associateWith {
        val sx = if (Random.nextBoolean()) 1 else -1
        val sy = if (Random.nextBoolean()) 1 else -1
        Fly(sx * (.35f + Random.nextFloat() * .5f), sy * (.25f + Random.nextFloat() * .45f), sx * (70 + Random.nextFloat() * 190))
    }

    // রূপান্তরে প্রতিটি কি-র শুরুর রং-ঘোরানো (পুরোনোর --hu)
    private val hue = keys.associateWith { listOf(90f, 150f, 210f, 270f, 330f).random() }

    /** CSS-এর hue-rotate() ও brightness() */
    private fun tint(deg: Float, b: Float): ColorFilter {
        val c = cos(Math.toRadians(deg.toDouble())).toFloat()
        val s = sin(Math.toRadians(deg.toDouble())).toFloat()
        return ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
            (.213f + c * .787f - s * .213f) * b, (.715f - c * .715f - s * .715f) * b, (.072f - c * .072f + s * .928f) * b, 0f, 0f,
            (.213f - c * .213f + s * .143f) * b, (.715f + c * .285f + s * .140f) * b, (.072f - c * .072f - s * .283f) * b, 0f, 0f,
            (.213f - c * .213f - s * .787f) * b, (.715f - c * .715f + s * .715f) * b, (.072f + c * .928f + s * .072f) * b, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )))
    }

    /** ফুল ফোটার আভা (box-shadow 0 0 22px 2px) আর রূপান্তরের রং বদল */
    private fun effects(k: String): Modifier = Modifier.drawWithContent {
        if (mode == "bloom") {
            val p = part(300f + bloomOrder.getValue(k) * 30f, 700f)
            val g = frames(p, CubicBezierEasing(.25f, .9f, .3f, 1f), 0f to 0f, .5f to 1f, 1f to 0f).coerceIn(0f, 1f)
            if (g > 0f) {
                val corner = 24.dp.toPx()
                for (i in 8 downTo 1) {
                    val grow = (2.dp.toPx() + 22.dp.toPx() * i / 8f) * g
                    drawRoundRect(
                        Theme.acc.copy(alpha = .11f * g), Offset(-grow, -grow),
                        Size(size.width + 2 * grow, size.height + 2 * grow), CornerRadius(corner + grow)
                    )
                }
            }
            drawContent()
        } else if (mode == "morph") {
            val p = part(300f + morphOrder.getValue(k) * 27f, 950f)
            val e = CubicBezierEasing(.3f, .85f, .3f, 1f)
            val deg = frames(p, e, 0f to hue.getValue(k), .57f to 0f, 1f to 0f)
            val light = frames(p, e, 0f to 1.8f, .57f to 1.3f, 1f to 1f)
            if (p >= 1f) drawContent() else drawIntoCanvas {
                it.saveLayer(Rect(Offset.Zero, size), Paint().apply { colorFilter = tint(deg, light) })
                drawContent()
                it.restore()
            }
        } else drawContent()
    }

    private fun part(delay: Float, dur: Float) = ((t - delay) / dur).coerceIn(0f, 1f)

    /** CSS keyframes: প্রতিটি ধাপে আলাদা করে বাঁক বসে */
    private fun frames(p: Float, e: Easing, vararg f: Pair<Float, Float>): Float {
        val i = f.indexOfLast { it.first <= p }.coerceIn(0, f.size - 2)
        val (a, x) = f[i]
        val (b, y) = f[i + 1]
        return x + (y - x) * e.transform(((p - a) / (b - a)).coerceIn(0f, 1f))
    }

    fun display(): Modifier = if (!running || mode == "off" || mode == "logo") Modifier else Modifier.graphicsLayer {
        when (mode) {
            "keys" -> {
                val e = CubicBezierEasing(.2f, .8f, .25f, 1f).transform(part(0f, 500f))
                alpha = e.coerceIn(0f, 1f); translationY = -26.dp.toPx() * (1 - e)
            }
            "bloom" -> {
                val e = CubicBezierEasing(.2f, .8f, .25f, 1f).transform(part(0f, 550f))
                alpha = e.coerceIn(0f, 1f); scaleX = .96f + .04f * e; scaleY = scaleX
            }
            else -> {
                val p = part(0f, 600f)
                val c = CubicBezierEasing(.2f, .9f, .25f, 1.1f)
                transformOrigin = TransformOrigin(.5f, 0f)
                alpha = frames(p, c, 0f to 0f, .6f to 1f, 1f to 1f).coerceIn(0f, 1f)
                scaleX = frames(p, c, 0f to .6f, .6f to 1.01f, 1f to 1f)
                scaleY = frames(p, c, 0f to .15f, .6f to 1.05f, 1f to 1f)
            }
        }
    }

    fun key(k: String): Modifier = if (!running || mode == "off" || mode == "logo") Modifier else Modifier.graphicsLayer {
        when (mode) {
            "keys" -> {
                val p = part(350f + keyOrder.getValue(k) * 34f, 620f)
                val e = CubicBezierEasing(.18f, .9f, .3f, 1.18f)
                val f = fly.getValue(k)
                val q = e.transform(p)
                val root = 360.dp.toPx()
                alpha = frames(p, e, 0f to 0f, .35f to 1f, 1f to 1f).coerceIn(0f, 1f)
                translationX = f.x * root * (1 - q); translationY = f.y * root * 2f * (1 - q)
                rotationZ = f.r * (1 - q); scaleX = .25f + .75f * q; scaleY = scaleX
            }
            "bloom" -> {
                val p = part(300f + bloomOrder.getValue(k) * 30f, 700f)
                val e = CubicBezierEasing(.25f, .9f, .3f, 1f)
                alpha = frames(p, e, 0f to 0f, .5f to 1f, 1f to 1f)
                scaleX = frames(p, e, 0f to 0f, .5f to 1.14f, .75f to .97f, 1f to 1f); scaleY = scaleX
                rotationZ = frames(p, e, 0f to -40f, .5f to 5f, .75f to -1f, 1f to 0f)
            }
            else -> {
                val p = part(300f + morphOrder.getValue(k) * 27f, 950f)
                val e = CubicBezierEasing(.3f, .85f, .3f, 1f)
                val v = keys.indexOf(k) % 5
                alpha = frames(p, e, 0f to 0f, .55f to 1f, 1f to 1f)
                cameraDistance = 12f
                val grow = frames(p, e, 0f to .06f, .57f to 1.18f, .81f to .98f, 1f to 1f)
                scaleX = grow; scaleY = grow
                when (v) {
                    0 -> rotationX = frames(p, e, 0f to -110f, .55f to 12f, .8f to -4f, 1f to 0f)
                    1 -> rotationZ = frames(p, e, 0f to -360f, .6f to 14f, .82f to -4f, 1f to 0f)
                    2 -> {
                        scaleX = frames(p, e, 0f to .06f, .28f to .32f, .56f to 1.32f, .78f to .94f, 1f to 1f)
                        scaleY = frames(p, e, 0f to .06f, .28f to 1.9f, .56f to .7f, .78f to 1.1f, 1f to 1f)
                    }
                    3 -> rotationY = frames(p, e, 0f to 170f, .55f to -16f, .8f to 4f, 1f to 0f)
                    else -> translationY = frames(p, e, 0f to 26f, .58f to -4f, 1f to 0f).dp.toPx()
                }
            }
        }
    }.then(effects(k)).graphicsLayer {
        shape = RoundedCornerShape(corner(k).coerceIn(0f, 50f).dp)
        clip = true
    }

    private fun corner(k: String): Float = when (mode) {
        "bloom" -> frames(part(300f + bloomOrder.getValue(k) * 30f, 700f), CubicBezierEasing(.25f, .9f, .3f, 1f), 0f to 50f, .5f to 30f, 1f to 16f)
        "morph" -> frames(part(300f + morphOrder.getValue(k) * 27f, 950f), CubicBezierEasing(.3f, .85f, .3f, 1f), 0f to 50f, .55f to 30f, 1f to 16f)
        else -> 16f
    }

    /** সময় চালায়; লোগো মোডে পুরো পর্দা ঢেকে রাখে, ছুঁলে সরে যায় */
    @Composable
    fun Overlay() {
        if (!running) return
        LaunchedEffect(Unit) {
            val end = if (mode == "logo") 650f else END
            animate(t, end, animationSpec = tween((end - t).toInt(), easing = LinearEasing)) { v, _ -> t = v }
            t = END
        }
        if (mode != "logo") return
        val context = LocalContext.current
        val logo = remember {
            runCatching { context.assets.open("splash_logo.webp").use { BitmapFactory.decodeStream(it).asImageBitmap() } }.getOrNull()
        }
        Box(
            Modifier.fillMaxSize().graphicsLayer { alpha = 1 - part(450f, 200f) }.background(Color(0xFF16171A))
                .pointerInput(Unit) { awaitPointerEventScope { awaitPointerEvent(); t = END } },
            Alignment.Center
        ) {
            if (logo != null) Image(
                logo, null,
                Modifier.size(132.dp).graphicsLayer {
                    val s = .94f + .06f * LinearOutSlowInEasing.transform(part(0f, 450f))
                    scaleX = s; scaleY = s
                }.clip(RoundedCornerShape(30.dp)).drawWithContent {
                    drawContent()
                    val x = size.width * (-1.2f + 2.4f * FastOutSlowInEasing.transform(part(80f, 420f)))
                    drawRect(Brush.linearGradient(
                        .3f to Color.Transparent, .5f to Color.White.copy(alpha = .6f), .7f to Color.Transparent,
                        start = Offset(x, 0f), end = Offset(x + size.width, size.height * .47f)
                    ))
                }
            )
        }
    }
}
