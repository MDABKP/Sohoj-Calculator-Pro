package com.mycalc.app

import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat

import androidx.compose.animation.core.Animatable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.*
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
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

    private var hist by mutableStateOf<List<HistItem>>(emptyList())
    private var histOpen by mutableStateOf(false)
    private var menuOpen by mutableStateOf(false)
    private var settingsOpen by mutableStateOf(false)
    private var aboutOpen by mutableStateOf(false)
    private val version by lazy { packageManager.getPackageInfo(packageName, 0).versionName ?: "" }

    private var tool by mutableStateOf("")

    private fun pick(key: String) {
        when (key) {
            "mode" -> { Feedback.tap(this); window.decorView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); Cfg.shop = !Cfg.shop; Cfg.save(); engine.clearForMode(); save() }
            "cl", "age", "pc", "tm", "temp", "wt", "len", "vl", "db", "time" -> { menuOpen = false; tool = key }
            "hist" -> { menuOpen = false; toggleHist(true) }
            "about" -> { menuOpen = false; aboutOpen = true }
            "set" -> { menuOpen = false; settingsOpen = true }
            else -> engine.toast("এটা পরের ধাপে আসবে")
        }
    }
    private var selected by mutableStateOf<Set<HistItem>?>(null)
    private var confirm by mutableStateOf(false)
    /** সদ্য মোছা হিসাব: (আগের জায়গা, হিসাব) */
    private var removed by mutableStateOf<List<Pair<Int, HistItem>>>(emptyList())

    private fun saveHist(list: List<HistItem>) {
        hist = list
        prefs.edit().putString("hist", HistItem.encode(list)).apply()
    }

    private var histClosing by mutableStateOf(false)
    /** অ্যানিমেশন শেষ হলে যেগুলো সত্যি মোছা হবে */
    private var leaving by mutableStateOf<List<HistItem>>(emptyList())

    // বন্ধ করলে আগে তালিকা সরে যায়, তারপর বন্ধ হয়
    private fun toggleHist(open: Boolean) {
        if (open) { histOpen = true; histClosing = false }
        else if (histOpen) histClosing = true
        selected = null
    }

    private fun delete(items: List<HistItem>) {
        if (leaving.isNotEmpty()) return
        leaving = hist.filter { it in items }
        selected = null
    }

    private fun commitDelete() {
        val items = leaving
        leaving = emptyList()
        removed = hist.withIndex().filter { it.value in items }.map { Pair(it.index, it.value) }
        saveHist(hist.filter { it !in items })
        selected = null
    }

    private fun undo() {
        val list = hist.toMutableList()
        removed.forEach { list.add(minOf(it.first, list.size), it.second) }
        saveHist(list.takeLast(HistItem.MAX))
        removed = emptyList()
    }

    private fun copy(text: String) {
        val clip = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clip.setPrimaryClip(ClipData.newPlainText("result", text))
        engine.toast("কপি হয়েছে")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Lang.load(this)
        Theme.load(this)
        Cfg.load(this)
        HistMode.load(this)
        if (savedInstanceState == null) Intro.start(Cfg.ia)
        prefs.getString("cur", null)?.let { engine.restore(it) }
        engine.toast = { Toast.makeText(this, Lang.ui(it), Toast.LENGTH_SHORT).show() }
        hist = HistItem.decode(prefs.getString("hist", "") ?: "")
        engine.onHistory = { HistMode.record(it.t); saveHist((hist + it).takeLast(HistItem.MAX)) }
        setContent {
            // ফোনের ফন্ট সাইজ যাই হোক, নকশা একই থাকবে
            val d = LocalDensity.current
            // ফোনের উপর-নিচের বার থিমের রঙে
            SideEffect {
                val t = Theme.p
                window.statusBarColor = t.bg.toArgb()
                window.navigationBarColor = t.bg.toArgb()
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = t.light
                    isAppearanceLightNavigationBars = t.light
                }
            }
            // লিস্টের উপরে/নিচে টানলে অ্যান্ড্রয়েডের বাড়তি রঙের আভা বন্ধ
            @OptIn(ExperimentalFoundationApi::class)
            CompositionLocalProvider(LocalDensity provides Density(d.density, 1f), LocalOverscrollConfiguration provides null) {
                BackHandler {
                    if (menuOpen) menuOpen = false
                    else if (aboutOpen) aboutOpen = false
                    else if (settingsOpen) settingsOpen = false
                    else if (selected != null) selected = null
                    else if (histOpen) toggleHist(false)
                    else moveTaskToBack(true)
                }
                CalculatorScreen()
            }
        }
        StartTime.measure(window)
    }

    private fun save() = prefs.edit().putString("cur", engine.save()).apply()

    @Composable
    private fun CalculatorScreen() {
        var screen by remember { mutableStateOf(engine.screen()) }
        fun refresh() { screen = engine.screen(); save() }
        // কমার ধরন বদলালে পর্দার লেখা নতুন করে সাজানো
        LaunchedEffect(Cfg.cg, Cfg.shop) { screen = engine.screen() }
        val rise = remember { Animatable(1f) }
        var riseFrom by remember { mutableStateOf(26) }
        val scope = rememberCoroutineScope()
        // C চাপলে পুরোনো লেখা ওপরে উড়ে যায় (পুরোনো অ্যাপের মতো ৪৫০ms)
        var ghost by remember { mutableStateOf<Engine.Screen?>(null) }
        val fly = remember { Animatable(0f) }
        var flyJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
        fun flyAway(old: Engine.Screen) {
            flyJob?.cancel()
            ghost = old
            flyJob = scope.launch {
                fly.snapTo(0f)
                fly.animateTo(1f, tween(450, easing = androidx.compose.animation.core.CubicBezierEasing(.42f, 0f, 1f, 1f)))
                ghost = null
            }
        }
        fun move(k: String) {
            val back = k == "back"
            if (k == "C" || (k == "=" && Cfg.rpe) || (back && Cfg.rpb)) {
                riseFrom = if (back) 12 else 26
                scope.launch { rise.snapTo(0f); rise.animateTo(1f, tween(if (back) 200 else 350)) }
            }
        }
        val actions = HistActions(
            close = { toggleHist(false) },
            use = { engine.use(it); toggleHist(false); refresh() },
            delete = { delete(it) },
            askDelete = { confirm = true },
            copy = { copy(it) }
        )
        BoxWithConstraints(Modifier.fillMaxSize().background(BG).systemBarsPadding(), Alignment.TopCenter) {
            LaunchedEffect(leaving) {
                val n = leaving.size
                if (n > 0) {
                    delay(if (n == 1) 200L else ((n - 1) * minOf(70f, 520f / n)).toLong() + 370L)
                    commitDelete()
                }
            }
            // শাটার: 0 = বন্ধ, 1 = পুরো নামানো। কিপ্যাড নিজের জায়গায় স্থির থাকে
            val drop = animateFloatAsState(
                if (histOpen && !histClosing) 1f else 0f,
                tween(350, easing = androidx.compose.animation.core.CubicBezierEasing(.25f, .1f, .25f, 1f)), label = "shutter"
            )
            val padFull = maxHeight * 0.6f
            val closed = maxHeight - padFull
            // খোলা অবস্থায় নিচে অল্প একটু কিপ্যাড দেখা যায়
            val peek = 28.dp
            val opened = maxHeight - peek
            // প্রতি ফ্রেমে পুরো পর্দা নতুন করে না এঁকে, শুধু দরকারি অংশ নড়ে
            val moving by remember { derivedStateOf { drop.value > 0f } }
            Box(Modifier.widthIn(max = 480.dp).fillMaxSize()) {
                Pad(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(padFull)) {
                    val old = screen
                    engine.press(it); refresh(); move(it)
                    if (it == "C") flyAway(old)
                }
                if (moving) Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(padFull)
                        .graphicsLayer { alpha = drop.value.coerceIn(0f, 1f) }
                        .background(Color.Black.copy(alpha = if (lightPanel()) .5f else .35f))
                        .pointerInput(Unit) { detectVerticalDragGestures { change, amount -> change.consume(); if (amount < -4f) toggleHist(false) } }
                        .clickable(remember { MutableInteractionSource() }, null) { toggleHist(false) }
                )
                Display({ drop.value.coerceIn(0f, 1f) }, screen, actions, Modifier.zIndex(if (moving) 1f else -1f).layout { m, c ->
                    val h = (closed + (opened - closed) * drop.value).roundToPx()
                    val p = m.measure(c.copy(minHeight = h, maxHeight = h))
                    layout(p.width, h) { p.place(0, 0) }
                }.then(Intro.display()), { Modifier.graphicsLayer { translationY = (1 - rise.value) * riseFrom.dp.toPx(); alpha = rise.value } }, ghost, { Modifier.graphicsLayer { translationY = -fly.value * 120.dp.toPx(); alpha = 1 - fly.value } }) { engine.paste(it); refresh() }
            }
            if (removed.isNotEmpty()) UndoBar(Modifier.align(Alignment.BottomCenter))
            SystemFont { Drawer(menuOpen, version, onClose = { menuOpen = false }, onPick = { pick(it) }) }
            SettingsScreen(settingsOpen, onBack = { settingsOpen = false })
            SystemFont { AboutScreen(aboutOpen, version, onBack = { aboutOpen = false }) }
        }
        if (tool.isNotEmpty()) Box(Modifier.fillMaxSize().background(BG).systemBarsPadding()) {
            when (tool) {
                "tm" -> WoodPage({ tool = "" }) { engine.onHistory(it) }
                "cl" -> ClothPage({ tool = "" }) { engine.onHistory(it) }
                "temp" -> TempPage { tool = "" }
                "wt", "len", "vl", "db", "time" -> key(tool) { ConvertPage(tool) { tool = "" } }
                "age" -> AgePage { tool = "" }
                else -> PercentPage({ tool = "" }) { engine.onHistory(it) }
            }
        }
        if (confirm) ConfirmDelete()
        Intro.Overlay()
    }

    @Composable
    private fun UndoBar(modifier: Modifier) {
        LaunchedEffect(removed) { delay(6000); removed = emptyList() }
        Row(
            modifier.padding(bottom = 16.dp)
                .background(Color(0xFF26272B), RoundedCornerShape(26.dp))
                .padding(start = 18.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val n = removed.size
            Text(if (n == 1) "মুছে ফেলা হয়েছে" else "$n টি হিসাব মুছে গেছে", color = Color.White, fontSize = 15.sp)
            TextButton(onClick = { undo() }) { Text("ফিরিয়ে আনুন", color = ACC, fontWeight = FontWeight.SemiBold) }
        }
    }

    @Composable
    private fun ConfirmDelete() {
        val sel = selected ?: return
        val all = sel.size == hist.size
        androidx.compose.ui.window.Dialog(onDismissRequest = { confirm = false }) {
            val pop = remember { Animatable(0f) }
            LaunchedEffect(Unit) { pop.animateTo(1f, tween(160)) }
            val shape = RoundedCornerShape(22.dp)
            Column(
                Modifier.widthIn(max = 320.dp).fillMaxWidth()
                    .graphicsLayer { alpha = pop.value; scaleX = .94f + .06f * pop.value; scaleY = .94f + .06f * pop.value }
                    .background(PANEL, shape).border(1.dp, Theme.p.line, shape)
                    .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val center = androidx.compose.ui.text.style.TextAlign.Center
                Text(if (all) "সব হিসাব মুছবেন?" else "নির্বাচিত হিসাব মুছবেন?", color = Theme.p.txt, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, textAlign = center)
                Text("${sel.size}টি হিসাব মুছে যাবে। মুছে ফেলার পর কিছুক্ষণ ‘ফিরিয়ে আনুন’ বাটন পাবেন।", Modifier.padding(top = 8.dp), color = DIM, fontSize = 14.sp, lineHeight = 20.sp, textAlign = center)
                Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(false, true).forEach { yes ->
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (yes) Color(0xFFE8432E) else Theme.p.memory)
                                .clickable { confirm = false; if (yes) delete(sel.toList()) }.padding(horizontal = 8.dp, vertical = 12.dp),
                            Alignment.Center
                        ) {
                            Text(if (!yes) "বাতিল" else if (all) "সব মুছুন" else "মুছুন", color = if (yes) Color.White else Theme.p.txt, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun Display(shut: () -> Float, s: Engine.Screen, actions: HistActions, modifier: Modifier, motion: () -> Modifier, ghost: Engine.Screen?, ghostMotion: () -> Modifier, onPaste: (String) -> Unit) {
        var menu by remember { mutableStateOf(false) }
        val clip = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val swipe = with(LocalDensity.current) { 28.dp.toPx() }
        // তালিকার শেষে পৌঁছে আরও ওপরে টানলে বন্ধ হয়
        val pullUp = remember {
            object : NestedScrollConnection {
                var total = 0f
                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    total = if (available.y < 0f) total + available.y else 0f
                    if (total < -swipe && histOpen) { total = 0f; toggleHist(false) }
                    return Offset.Zero
                }
            }
        }
        Column(
            modifier.fillMaxWidth()
                // নিচে টানলে আগের হিসাব খোলে, ওপরে টানলে বন্ধ
                .pointerInput(Unit) {
                    var total = 0f
                    detectVerticalDragGestures(onDragStart = { total = 0f }) { change, amount ->
                        change.consume()
                        total += amount
                        if (total > swipe && !histOpen) { total = 0f; toggleHist(true) }
                        else if (total < -swipe && histOpen) { total = 0f; toggleHist(false) }
                    }
                }
                .nestedScroll(pullUp)
                .background(
                    // হালকা থিমে ইতিহাস খোলা থাকলে পেছনের রং বদলায় (পুরোনো অ্যাপের মতো)
                    if (histOpen) (if (lightPanel()) BG.copy(alpha = .93f) else PANEL.copy(alpha = .86f)) else PANEL,
                    RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                )
                .padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 16.dp)
        ) {
            if (histOpen) {
                val show = remember { Animatable(0f) }
                LaunchedEffect(histClosing) {
                    if (histClosing) {
                        show.animateTo(0f, tween(350, easing = androidx.compose.animation.core.CubicBezierEasing(.42f, 0f, 1f, 1f)))
                        histOpen = false
                        histClosing = false
                    } else {
                        withFrameNanos { }
                        show.animateTo(1f, tween(350, easing = androidx.compose.animation.core.CubicBezierEasing(0f, 0f, .58f, 1f)))
                    }
                }
                SystemFont {
                    HistoryList(hist, selected, { selected = it }, actions, leaving, Modifier.weight(1f), Modifier.graphicsLayer {
                        alpha = show.value
                        translationY = -(if (histClosing) 60 else 36).dp.toPx() * (1 - show.value)
                    })
                }
            } else {
                Row(Modifier.height(36.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.offset(x = (-12).dp)) { MenuButton { menuOpen = true } }
                    Text(Lang.ui(s.mem), Modifier.weight(1f).offset(y = (-2).dp), color = DIM, fontSize = 22.sp, maxLines = 1)
                    Text(
                        Lang.ui(if (Cfg.shop) "দোকান মোড" else "সাধারণ মোড"), color = DIM, fontSize = 10.sp, lineHeight = 13.sp, maxLines = 1,
                        modifier = Modifier.padding(end = 8.dp)
                            .border(1.dp, DIM.copy(alpha = .45f), RoundedCornerShape(50))
                            .padding(horizontal = 7.dp, vertical = 1.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
            }
            // শাটার যত নামে, লেখা তত ছোট হয়। ফন্ট না বদলে পুরো লাইনটা ছোট করা হয়, তাই লাফায় না
            val subShrink = Modifier.shrink { 1f - shut() * 8f / 30f }
            val mainShrink = Modifier.shrink { 1f - shut() * 32f / 76f }
            Box {
                val subBox = subShrink.height(48.dp).padding(bottom = 8.dp)
                Line(s.sub, 30f, 30f, DIM, FontWeight.Normal, subBox, fade = 30.dp)
                if (ghost != null && ghost.sub.isNotEmpty()) Line(ghost.sub, 30f, 30f, DIM, FontWeight.Normal, ghostMotion().then(subBox), fade = 30.dp)
            }
            // হিসাব আর ফলের মাঝের দাগ
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x8C808080)))
            Box {
                Line(
                    s.main, 76f, 36f, Theme.p.txt, FontWeight.Medium,
                    motion().then(mainShrink).padding(top = 6.dp).combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                        onLongClick = { menu = true }
                    ), fade = 44.dp, lineFactor = 1.15f
                )
                if (ghost != null) Line(
                    ghost.main, 76f, 36f, Theme.p.txt, FontWeight.Medium,
                    ghostMotion().then(mainShrink).padding(top = 6.dp), fade = 44.dp, lineFactor = 1.15f
                )
                DropdownMenu(menu, { menu = false }, Modifier.background(Theme.p.key)) {
                    DropdownMenuItem(text = { Text("কপি", color = Theme.p.txt) }, onClick = {
                        menu = false
                        if (s.main == "ত্রুটি") engine.toast("কপি করার মতো ফলাফল নেই")
                        else {
                            val t = s.main.replace(",", "").replaceFirst("−", "-")
                            clip.setPrimaryClip(ClipData.newPlainText("result", t))
                            engine.toast("কপি হয়েছে")
                        }
                    })
                    DropdownMenuItem(text = { Text("পেস্ট", color = Theme.p.txt) }, onClick = {
                        menu = false
                        val t = clip.primaryClip?.getItemAt(0)?.coerceToText(this@MainActivity)
                        onPaste(t?.toString() ?: "")
                    })
                }
            }
            Handle(histOpen) { toggleHist(!histOpen || histClosing) }
            // নোট নিচের ফাঁকা জায়গায় বসে, তাই বাকি লেখা সরে না
            Box(Modifier.fillMaxWidth().height(0.dp).wrapContentHeight(Alignment.Top, unbounded = true)) {
                if (s.note.isNotEmpty() && !histOpen) Line(s.note, 13f, 11f, DIM, FontWeight.Normal, Modifier.offset(y = (-4).dp).padding(horizontal = 4.dp), fade = 12.dp)
            }
        }
    }

    /** ফলের নিচের তীর চিহ্ন: চাপলে আগের হিসাব খোলে বা বন্ধ হয় */
    @Composable
    private fun Handle(open: Boolean, onClick: () -> Unit) {
        val path = remember(open) { PathParser().parsePathString(if (open) "M6 15l6-6 6 6" else "M6 9l6 6 6-6").toPath() }
        val color = DIM
        val label = Lang.ui(if (open) "বন্ধ করুন" else "আগের হিসাব")
        Box(
            Modifier.fillMaxWidth().height(34.dp)
                .semantics { contentDescription = label }
                .clickable(remember { MutableInteractionSource() }, null, onClick = onClick),
            Alignment.TopCenter
        ) {
            Canvas(Modifier.offset(y = 10.dp).size(26.dp)) {
                scale(size.width / 24f, size.height / 24f, pivot = Offset.Zero) {
                    drawPath(path, color, style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }

    /** এক লাইনের লেখা, ডানে সাঁটা: না আঁটলে ছোট হয়, তারপরও না আঁটলে সরানো যায় */
    @Composable
    private fun Line(text: String, max: Float, min: Float, color: Color, weight: FontWeight, modifier: Modifier, fade: Dp, lineFactor: Float? = null) {
        BoxWithConstraints(modifier.fillMaxWidth(), Alignment.CenterEnd) {
            val text = Lang.ui(text)
            val measurer = rememberTextMeasurer()
            val width = constraints.maxWidth
            val fullWidth = maxWidth
            fun style(size: Float) = TextStyle(color = color, fontSize = size.sp, fontWeight = weight)
            var size = max
            while (size > min && measurer.measure(text, style(size), softWrap = false).size.width > width) size -= 1f
            val shown = if (lineFactor == null) style(size) else style(size).copy(
                lineHeight = (size * lineFactor).sp,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
            )
            // লেখার আকার ছোট হলে লাইনের উচ্চতাও কমে (পুরোনো অ্যাপের মতো)
            val height = if (lineFactor == null) Modifier.fillMaxHeight() else Modifier.height((size * lineFactor).dp)
            val scroll = rememberScrollState()
            LaunchedEffect(text, scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
            Box(height.fillMaxWidth().edgeFade(scroll, fade).horizontalScroll(scroll), Alignment.CenterStart) {
                Box(Modifier.widthIn(min = fullWidth), Alignment.CenterEnd) {
                    Text(text, style = shown, maxLines = 1, softWrap = false)
                }
            }
        }
    }

    /** লম্বা লেখার যে পাশে আরও লেখা লুকানো, সেই পাশ ঝাপসা হয়ে মিলিয়ে যায় */
    private fun Modifier.edgeFade(scroll: ScrollState, fade: Dp): Modifier =
        graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
            drawContent()
            val w = fade.toPx()
            if (scroll.value > 1) drawRect(
                Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), 0f, w), blendMode = BlendMode.DstIn
            )
            if (scroll.value < scroll.maxValue - 1) drawRect(
                Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), size.width - w, size.width), blendMode = BlendMode.DstIn
            )
        }

    @Composable
    private fun Pad(modifier: Modifier, press: (String) -> Unit) {
        val gap = 9.dp
        BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp)) {
            // পুরোনো অ্যাপের গ্রিড: ৪ কলাম, ৬ সারি — সব বোতাম সমান
            val h = ((maxHeight - gap * 5) / 6).coerceAtLeast(0.dp)
            val w = ((maxWidth - gap * 3) / 4).coerceAtLeast(0.dp)
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                @Composable
                fun keys(vararg k: String) =
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        k.forEach { Key(it, Modifier.size(w, h), press) }
                    }
                keys("mc", "m+", "m-", "mr")
                keys("C", "÷", "×", "back")
                keys("7", "8", "9", "−")
                // + বোতাম দুই সারি জুড়ে
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                        keys("4", "5", "6")
                        keys("1", "2", "3")
                    }
                    Key("+", Modifier.size(w, h * 2 + gap), press)
                }
                keys("%", "0", ".", "=")
            }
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
        val lit = pressed && Cfg.flash
        val context = LocalContext.current
        val brush = if (lit) SolidColor(ACC) else Theme.keyBrush(k)
        Box(
            modifier.then(Intro.key(k)).scale(scale).background(brush, RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = if (pressed && !lit) .18f else 0f), RoundedCornerShape(16.dp))
                .semantics { role = Role.Button; onClick { tap(); true } }
                .pointerInput(k) {
                    awaitEachGesture {
                        awaitFirstDown()
                        pressed = true
                        Feedback.tap(context)
                        tap() // আগের অ্যাপের মতো আঙুল ছোঁয়ামাত্র
                        waitForUpOrCancellation()
                        scope.launch { delay(100); pressed = false }
                    }
                },
            Alignment.Center
        ) {
            // বাংলা সংখ্যা চালু থাকলে অঙ্কের বোতামেও বাংলা
            Text(if (k == "back") "⌫" else if (k[0].isDigit()) Lang.ui(k) else k, color = if (lit) Color.White else Theme.keyText(k), fontSize = if (k.startsWith("m")) 28.sp else 34.sp)
        }
    }
}

private val BG: Color get() = Theme.p.bg
private val PANEL: Color get() = Theme.p.panel
private val KEY: Color get() = Theme.p.key
private val DIM: Color get() = Theme.p.dim
private val ACC: Color get() = Theme.acc

private fun lightPanel() = Theme.p.id in listOf("light", "cream", "cpastel")

/** ডান কিনারা ঠিক রেখে লেখার পুরো লাইন ছোট করে (GPU দিয়ে, তাই মসৃণ) */
private fun Modifier.shrink(scale: () -> Float) = layout { m, c ->
    val k = scale()
    val w = (c.maxWidth / k).roundToInt()
    val p = m.measure(c.copy(minWidth = w, maxWidth = w))
    layout(c.maxWidth, (p.height * k).roundToInt()) {
        p.placeWithLayer(0, 0) { scaleX = k; scaleY = k; transformOrigin = TransformOrigin(0f, 0f) }
    }
}
