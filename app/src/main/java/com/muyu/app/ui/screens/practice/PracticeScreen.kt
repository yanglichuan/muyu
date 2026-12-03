package com.muyu.app.ui.screens.practice

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muyu.app.ui.MuyuViewModel
import com.muyu.app.ui.components.PageHeading
import com.muyu.app.ui.components.TempleCard
import com.muyu.app.ui.theme.LocalAppColors

private data class Tempo(val bpm: Int, val name: String)

private val tempos = listOf(Tempo(72, "慢板"), Tempo(96, "中板"), Tempo(132, "急板"))

@Composable
fun PracticeScreen(viewModel: MuyuViewModel) {
    val colors = LocalAppColors.current
    val practice by viewModel.practice.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    DisposableEffect(viewModel) {
        onDispose { viewModel.stopPractice(interrupted = true) }
    }

    Column(Modifier.fillMaxSize().padding(bottom = 12.dp)) {
        PageHeading("功课", "十六声。敲在圈收紧的时候。")
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tempos.forEach { tempo ->
                val selected = practice.bpm == tempo.bpm && (practice.running || practice.result != null)
                Button(
                    onClick = { viewModel.startPractice(tempo.bpm) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) colors.accent else colors.accentSoft,
                        contentColor = if (selected) Color(0xFF2A1C10) else colors.accent
                    )
                ) {
                    Text("${tempo.name}\n${tempo.bpm}", textAlign = TextAlign.Center)
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val ring = practice.ring
            Canvas(Modifier.fillMaxSize().padding(36.dp)) {
                val radius = size.minDimension / 2f
                val scale = 1.35f - ring * 0.65f
                drawCircle(
                    color = colors.accent.copy(alpha = 0.18f + ring * 0.55f),
                    radius = radius * scale,
                    style = Stroke(width = 3.dp.toPx())
                )
                drawCircle(
                    color = colors.accent.copy(alpha = 0.08f),
                    radius = radius * 0.72f,
                    center = Offset(center.x, center.y)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = practice.count.ifEmpty { "○" },
                    color = colors.inkPrimary,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 64.sp
                )
                Text(
                    text = practice.judge.ifEmpty { practice.status },
                    color = if (practice.judge == "正好") colors.accent else colors.inkSecondary,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
        if (practice.result != null) {
            TempleCard(Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                Text(practice.result.orEmpty(), color = colors.inkPrimary, fontSize = 16.sp)
            }
        }
        Button(
            onClick = {
                if (state.haptic) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.practiceTap()
            },
            enabled = practice.running,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).height(64.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = Color(0xFF2A1C10),
                disabledContainerColor = colors.elevatedSurface,
                disabledContentColor = colors.inkMuted
            )
        ) {
            Text(if (practice.running) "应声" else "先选一个板式", fontSize = 18.sp, fontFamily = FontFamily.Serif)
        }
    }
}
