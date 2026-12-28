package com.mycalc.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.launch

class PickRequest(val title: String, val options: List<Pair<Int, String>>, val selected: Int, val scrollTo: Int, val dimZero: Boolean = false, val set: (Int) -> Unit)

/** পুরোনো অ্যাপের নিচ থেকে ওঠা তালিকা-প্যানেল (.usw .ush .uit) */
object PickSheet {
    var request by mutableStateOf<PickRequest?>(null)

    @Composable
    fun Host() {
        val r = request ?: return
        val shown = remember(r) { Animatable(0f) }
        val scope = rememberCoroutineScope()
        // তালিকা খোলার সাথে সাথে কিবোর্ড বন্ধ
        val focus = LocalFocusManager.current
        LaunchedEffect(r) { focus.clearFocus(force = true) }
        LaunchedEffect(r) { shown.animateTo(1f, tween(320, easing = CubicBezierEasing(.2f, .85f, .25f, 1f))) }
        DisposableEffect(Unit) { onDispose { request = null } }
        fun close() {
            scope.launch {
                shown.animateTo(0f, tween(260, easing = CubicBezierEasing(.3f, 0f, .9f, .6f)))
                request = null
            }
        }
        BackHandler { close() }
        val none = remember { MutableInteractionSource() }
        BoxWithConstraints(Modifier.fillMaxSize(), Alignment.BottomCenter) {
            val max = maxHeight * .75f
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = shown.value }.background(Color.Black.copy(alpha = .52f))
                .clickable(none, null) { close() })
            val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            Column(
                Modifier.padding(horizontal = 20.dp).widthIn(max = 520.dp).fillMaxWidth().heightIn(max = max)
                    .graphicsLayer { translationY = (1 - shown.value) * size.height * 1.05f }
                    .clip(shape).background(lerp(Theme.p.key, Theme.p.txt, .1f))
                    .border(1.dp, Theme.p.txt.copy(alpha = .2f), shape).clickable(none, null) {}
            ) {
                Text(r.title, Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 12.dp), color = Theme.p.txt, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(Theme.p.txt.copy(alpha = .2f)))
                // বাছাই করা ঘরটা মাঝামাঝি দেখায়
                val list = rememberLazyListState((r.options.indexOfFirst { it.first == r.scrollTo } - 4).coerceAtLeast(0))
                LazyColumn(state = list, modifier = Modifier.weight(1f, fill = false), contentPadding = PaddingValues(8.dp)) {
                    items(r.options) { (value, name) ->
                        val on = value == r.selected
                        val color = if (on) Theme.acc else if (value == 0 && r.dimZero) Theme.p.dim else Theme.p.txt
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(if (on) Theme.acc.copy(alpha = .22f) else Color.Transparent)
                                .clickable { r.set(value); close() }.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(name, Modifier.weight(1f), color = color, fontSize = 17.sp)
                            if (on) Text("✓", color = Theme.acc, fontSize = 18.sp)
                        }
                    }
                }
            }
        }
    }
}
