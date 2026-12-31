package com.mycalc.app

import androidx.compose.ui.text.drawText
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.roundToInt
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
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
import androidx.compose.ui.text.style.TextMotion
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
            val t = Theme.p // এখানে পড়লে থিম বদলালেই আবার চলে
            SideEffect {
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
            // বাম মেনুর মতো একই গতি: আগে তালিকা তৈরি হয়, তারপর শাটার পিছলে নামে
            val drop = remember { Animatable(0f) }
            LaunchedEffect(histOpen, histClosing) {
                if (histOpen && !histClosing) {
                    withFrameNanos { }
                    withFrameNanos { }
                    drop.animateTo(1f, tween(Cfg.ms(320), easing = androidx.compose.animation.core.CubicBezierEasing(.2f, .85f, .25f, 1f)))
                } else if (histOpen) {
                    drop.animateTo(0f, tween(Cfg.ms(240), easing = androidx.compose.animation.core.CubicBezierEasing(.4f, 0f, 1f, 1f)))
                    histOpen = false
                    histClosing = false
                }
            }
            val padFull = maxHeight * 0.6f
            val closed = maxHeight - padFull
            // খোলা অবস্থায় নিচে অল্প একটু কিপ্যাড দেখা যায়
            val peek = 28.dp
            val opened = maxHeight - peek
            Box(Modifier.widthIn(max = 480.dp).fillMaxSize().then(if (histOpen) Modifier.clipToBounds() else Modifier)) {
                Pad(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(padFull)) {
                    val old = screen
                    engine.press(it); refresh(); move(it)
                    if (it == "C") flyAway(old)
                }
                if (histOpen) Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(padFull)
                        .graphicsLayer { alpha = drop.value.coerceIn(0f, 1f) }
                        .background(Color.Black.copy(alpha = .5f))
                        .pointerInput(Unit) {
                            // গতি যা-ই হোক, অল্প ওপরে টানলেই বন্ধ
                            var total = 0f
                            detectVerticalDragGestures(onDragStart = { total = 0f }) { change, amount ->
                                change.consume()
                                total += amount
                                if (total < -8.dp.toPx()) toggleHist(false)
                            }
                        }
                        .clickable(remember { MutableInteractionSource() }, null) { toggleHist(false) }
                )
                Display({ drop.value.coerceIn(0f, 1f) }, screen, actions, Modifier.zIndex(if (histOpen) 1f else -1f).height(if (histOpen) opened else closed).graphicsLayer { if (histOpen) translationY = -(opened - closed).toPx() * (1f - drop.value) }.then(Intro.display()), { Modifier.graphicsLayer { translationY = (1 - rise.value) * riseFrom.dp.toPx(); alpha = rise.value } }, ghost, { Modifier.graphicsLayer { translationY = -fly.value * 120.dp.toPx(); alpha = 1 - fly.value } }) { engine.paste(it); refresh() }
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
        val swipe = with(LocalDensity.current) { 12.dp.toPx() }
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
                        else if (total < -swipe / 3 && histOpen) { total = 0f; toggleHist(false) }
                    }
                }
                .nestedScroll(pullUp)
                .background(
                    // হালকা থিমে ইতিহাস খোলা থাকলে পেছনের রং বদলায় (পুরোনো অ্যাপের মতো)
                    if (histOpen) (if (Theme.p.id in listOf("light", "cream", "cpastel")) BG else PANEL) else PANEL,
                    RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                )
                .padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 8.dp)
        ) {
            if (histOpen) {
                SystemFont {
                    HistoryList(hist, selected, { selected = it }, actions, leaving, Modifier.weight(1f), Modifier)
                }
            } else {
                Row(Modifier.height(36.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.offset(x = (-12).dp)) { MenuButton { menuOpen = true } }
                    Text(Lang.ui(s.mem), Modifier.weight(1f).offset(y = (-2).dp), color = DIM, fontSize = 22.sp, maxLines = 1)
                    InkChip(Lang.ui(if (Cfg.shop) "দোকান মোড" else "সাধারণ মোড"), DIM, Modifier.padding(end = 8.dp))
                }
                Spacer(Modifier.weight(1f))
            }
            // খোলা অবস্থায় তালিকা আর হিসাবের মাঝে ফাঁকা
            if (histOpen) Box(Modifier.layout { m, c ->
                val placed = m.measure(c)
                layout(placed.width, (placed.height * shut()).roundToInt()) {}
            }.fillMaxWidth().height(8.dp))
            // ইনপুট ও ফলাফল একই হারে, একই সময়ে ছোট-বড় হয়
            Recompose {
            val k = shut()
            val subSize = 30f - 8f * k
            val mainSize = { 76f - 32f * shut() }
            Box {
                val subBox = Modifier.height((48f - 12f * k).dp).padding(bottom = 8.dp)
                Line(s.sub, subSize, subSize, DIM, FontWeight.Normal, subBox, fade = 30.dp, lineFactor = 1.25f)
                if (ghost != null && ghost.sub.isNotEmpty()) Line(ghost.sub, subSize, subSize, DIM, FontWeight.Normal, ghostMotion().then(subBox), fade = 30.dp, lineFactor = 1.25f)
            }
            // হিসাব আর ফলের মাঝের দাগ
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x8C808080)))
            Box {
                Line(
                    s.main, 76f, 36f, Theme.p.txt, FontWeight.Medium,
                    motion().padding(top = 6.dp).combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                        onLongClick = { menu = true }
                    ), fade = 44.dp, lineFactor = 1.15f, to = mainSize, result = s.sub.endsWith(" =")
                )
                if (ghost != null) Line(
                    ghost.main, 76f, 36f, Theme.p.txt, FontWeight.Medium,
                    ghostMotion().padding(top = 6.dp), fade = 44.dp, lineFactor = 1.15f, to = mainSize, result = ghost.sub.endsWith(" =")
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
            }
            // নোটের নিজের সারি; নোট না থাকলেও জায়গাটা থাকে, তাই লেখা লাফায় না
            Box(Modifier.fillMaxWidth().layout { m, c ->
                val placed = m.measure(c)
                layout(placed.width, (placed.height * (1f - shut())).roundToInt()) { placed.place(0, 0) }
            }.padding(top = 5.dp).height(22.dp), Alignment.Center) {
                if (s.note.isNotEmpty() && !histOpen) Line(s.note, 13f, 11f, DIM, FontWeight.Normal, Modifier.padding(horizontal = 4.dp), fade = 12.dp)
            }
            Handle(histOpen, shut) { toggleHist(!histOpen || histClosing) }
        }
    }

    /** ভেতরের লেখা বদলালে শুধু এই অংশ নতুন করে আঁকা হয় */
    @Composable
    private fun Recompose(content: @Composable () -> Unit) = content()

    /** ফলের নিচের তীর চিহ্ন: চাপলে আগের হিসাব খোলে বা বন্ধ হয় */
    @Composable
    private fun Handle(open: Boolean, shut: () -> Float, onClick: () -> Unit) {
        val path = remember { PathParser().parsePathString("M6 9l6 6 6-6").toPath() }
        val color = DIM
        val label = Lang.ui(if (open) "বন্ধ করুন" else "আগের হিসাব")
        Box(
            Modifier.fillMaxWidth().height(28.dp)
                .semantics { contentDescription = label }
                .clickable(remember { MutableInteractionSource() }, null, onClick = onClick),
            Alignment.TopCenter
        ) {
            Canvas(Modifier.offset(y = 4.dp).size(26.dp)) {
                scale(size.width / 24f, size.height / 24f, pivot = Offset.Zero) {
                    rotate(180f * shut(), pivot = Offset(12f, 12f)) { drawPath(path, color, style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
                }
            }
        }
    }

    /** এক লাইনের লেখা, ডানে সাঁটা: না আঁটলে ছোট হয়, তারপরও না আঁটলে সরানো যায় */
    @Composable
    private fun Line(text: String, max: Float, min: Float, color: Color, weight: FontWeight, modifier: Modifier, fade: Dp, lineFactor: Float? = null, to: (() -> Float)? = null, result: Boolean = false) {
        BoxWithConstraints(modifier.fillMaxWidth(), Alignment.CenterEnd) {
            val text = Lang.ui(text)
            val measurer = rememberTextMeasurer()
            val width = constraints.maxWidth
            val fullWidth = maxWidth
            fun style(size: Float) = TextStyle(color = color, fontSize = size.sp, fontWeight = weight, textMotion = TextMotion.Animated)
            var size = max
            while (size > min && measurer.measure(text, style(size), softWrap = false).size.width > width) size -= 1f
            val shown = if (lineFactor == null) style(size) else style(size).copy(
                lineHeight = (size * lineFactor).sp,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
            )
            // লেখার আকার ছোট হলে লাইনের উচ্চতাও কমে (পুরোনো অ্যাপের মতো)
            val height = if (lineFactor == null) Modifier.fillMaxHeight() else Modifier.height((size * lineFactor).dp)
            val scroll = rememberScrollState()
            // "=" এর পরের দশমিক ফল শুরু থেকে দেখায়, শুধু পূর্ণ অংশ পুরো ধরলে (শুধু দেখানো, হিসাব অপরিবর্তিত)
            val dots = measurer.measure("…", style(size))
            val fromStart = result && '.' in text && text.none { it == 'e' || it == 'E' } &&
                measurer.measure(text.substringBefore('.') + ".", style(size), softWrap = false).size.width < width - dots.size.width
            LaunchedEffect(text, scroll.maxValue, fromStart) { scroll.scrollTo(if (fromStart) 0 else scroll.maxValue) }
            // ডানে আরও অঙ্ক বাকি থাকলে "…"
            val more = Modifier.drawWithContent {
                if (fromStart && scroll.value < scroll.maxValue - 1) {
                    val x = this.size.width - dots.size.width
                    clipRect(right = x) { this@drawWithContent.drawContent() }
                    drawText(dots, topLeft = Offset(x, (this.size.height - dots.size.height) / 2))
                } else drawContent()
            }
            val fit = size
            // প্যানেল নামার সময় লেখা নতুন করে না সাজিয়ে ছবির মতো ছোট হয়, তাই কাঁপে না
            val shrink = Modifier.layout { m, c ->
                val placed = m.measure(c)
                val f = if (to == null) 1f else minOf(1f, to() / fit)
                layout(placed.width, (placed.height * f).roundToInt()) {
                    placed.placeWithLayer(0, 0) {
                        scaleX = f
                        scaleY = f
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0f)
                    }
                }
            }
            Box(shrink.then(height).fillMaxWidth().then(more).edgeFade(scroll, fade).horizontalScroll(scroll), Alignment.CenterStart) {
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
