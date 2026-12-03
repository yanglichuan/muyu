package com.muyu.app.ui.screens.altar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muyu.app.domain.model.MuyuLogic
import com.muyu.app.ui.MuyuViewModel
import com.muyu.app.ui.components.WoodenFish
import com.muyu.app.ui.theme.LocalAppColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class FloatLine(val id: Long, val text: String, val crit: Boolean)

@Composable
fun AltarScreen(viewModel: MuyuViewModel) {
    val colors = LocalAppColors.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val hits by viewModel.hits.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val floats = remember { mutableStateListOf<FloatLine>() }
    var dismissedKey by rememberSaveable { mutableStateOf("") }
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(80)
        }
    }
    val preview = MuyuLogic.signinPreview(state, now)
    val slipKey = "${state.createdAt}:${state.signinClaimed}"
    val rank = MuyuLogic.rankOf(state.lifetime)
    val comboVisible = state.combo > 1 && (now - state.lastKnockAt) in 0L..MuyuLogic.COMBO_WINDOW
    val auto = MuyuLogic.AUTOS.find { it.id == state.auto }

    LaunchedEffect(viewModel) {
        var nextId = 0L
        viewModel.feedback.collect { feedback ->
            nextId += 1
            val line = FloatLine(nextId, feedback.text, feedback.crit || feedback.bell)
            floats.add(0, line)
            while (floats.size > 4) floats.removeAt(floats.lastIndex)
            launch {
                delay(680)
                floats.remove(line)
            }
            if (feedback.manual && viewModel.state.value.haptic) {
                val kind = if (feedback.crit || feedback.bell) {
                    HapticFeedbackType.LongPress
                } else {
                    HapticFeedbackType.TextHandleMove
                }
                haptic.performHapticFeedback(kind)
            }
        }
    }
    LaunchedEffect(state.auto) {
        val hired = MuyuLogic.AUTOS.find { it.id == state.auto } ?: return@LaunchedEffect
        if (hired.rate <= 0) return@LaunchedEffect
        while (true) {
            delay((1000.0 / hired.rate).toLong().coerceAtLeast(1L))
            viewModel.autoKnock()
        }
    }

    if (preview.available && dismissedKey != slipKey) {
        AlertDialog(
            onDismissRequest = { dismissedKey = slipKey },
            containerColor = colors.cardSurface,
            titleContentColor = colors.inkPrimary,
            textContentColor = colors.inkSecondary,
            title = { Text("今日香", fontFamily = FontFamily.Serif) },
            text = { Text("连续第 ${preview.streak} 天。这一炷是 ${preview.reward} 功德。") },
            confirmButton = {
                TextButton(onClick = viewModel::claimSignin) { Text("领了") }
            },
            dismissButton = {
                TextButton(onClick = { dismissedKey = slipKey }) { Text("先不领") }
            }
        )
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "夜殿木鱼",
                    color = colors.inkPrimary,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp
                )
                Text(
                    text = if (rank.next != null && rank.nextName != null) {
                        "${rank.name} · 距${rank.nextName}还差 ${MuyuLogic.formatNum(rank.next - state.lifetime)}"
                    } else {
                        rank.name
                    },
                    color = colors.inkSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            if (comboVisible) {
                Text(
                    text = "连击 ${state.combo}",
                    color = colors.accent,
                    modifier = Modifier
                        .background(colors.accentSoft, RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
        Text(
            text = MuyuLogic.formatNum(state.lifetime),
            color = colors.inkPrimary,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 56.sp,
            modifier = Modifier.padding(top = 10.dp)
        )
        Text(
            text = "再 ${MuyuLogic.bellRemain(state.knocks)} 声到百八",
            color = colors.inkMuted,
            fontSize = 13.sp
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            WoodenFish(
                skin = state.skin,
                scene = state.scene,
                hitToken = hits,
                particles = state.particles,
                onKnock = viewModel::knock,
                modifier = Modifier.fillMaxSize()
            )
            Column(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                floats.forEach { line ->
                    Text(
                        text = line.text,
                        color = if (line.crit) colors.accent else colors.inkPrimary,
                        fontFamily = FontFamily.Serif,
                        fontSize = 22.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
            if (state.knocks == 0L) {
                Text(
                    text = "点一下",
                    color = colors.inkMuted,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(bottom = if (auto == null) 12.dp else 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("结余 ${MuyuLogic.formatNum(state.merit)}", color = colors.inkSecondary)
            Text("今日 ${MuyuLogic.formatNum(state.dailyMerit)}", color = colors.inkSecondary)
        }
        if (auto != null) {
            Text(
                text = "${auto.name}在敲 · 每秒 ${auto.rate} 下",
                color = colors.accent,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }
}
