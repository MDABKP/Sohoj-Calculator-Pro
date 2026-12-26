package com.mycalc.app

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PAGE_BG = Color(0xFF14151A)
private val CARD = Color(0xFF2F3036)
private val ORANGE = Color(0xFFF5900A)

/** সেটিংস (এখন শুধু ভাষা; বাকিগুলো পরে) */
@Composable
fun SettingsScreen(open: Boolean, onBack: () -> Unit) {
    val dx = with(LocalDensity.current) { 100.dp.roundToPx() }
    AnimatedVisibility(
        open,
        enter = slideInHorizontally(tween(500)) { dx } + fadeIn(tween(500)),
        exit = slideOutHorizontally(tween(380)) { dx } + fadeOut(tween(380))
    ) {
        Column(Modifier.fillMaxSize().background(PAGE_BG).pointerInput(Unit) {}, horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(CARD).clickable(onClick = onBack),
                    Alignment.Center
                ) { LineIcon("M15 5l-7 7 7 7", Color.White, Modifier.size(24.dp)) }
                Spacer(Modifier.width(10.dp))
                Text("সেটিংস", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
            }
            Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
                Text("ভাষা", Modifier.padding(start = 6.dp, top = 12.dp, bottom = 6.dp), color = ORANGE, fontSize = 14.sp)
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CARD)) {
                    Choice("বাংলা", !Lang.en) { Lang.setEnglish(false) }
                    Choice("English", Lang.en) { Lang.setEnglish(true) }
                    Row(
                        Modifier.fillMaxWidth().clickable(enabled = !Lang.en) { Lang.setBnNumbers(!Lang.bnNum) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("বাংলা সংখ্যা", Modifier.weight(1f), color = if (Lang.en) Color.Gray else Color.White, fontSize = 16.sp)
                        Switch(
                            Lang.bnNum, { Lang.setBnNumbers(it) }, enabled = !Lang.en,
                            colors = SwitchDefaults.colors(checkedTrackColor = ORANGE, checkedThumbColor = Color.White)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Choice(label: String, on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), color = Color.White, fontSize = 16.sp)
        RadioButton(on, onClick, colors = RadioButtonDefaults.colors(selectedColor = ORANGE))
    }
}
