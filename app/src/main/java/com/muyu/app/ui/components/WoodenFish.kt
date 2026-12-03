package com.muyu.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private data class FishTone(
    val highlight: Color,
    val body: Color,
    val shadow: Color,
    val line: Color,
    val glow: Color
)

private val tones = mapOf(
    "lacquer" to FishTone(Color(0xFFE7A090), Color(0xFF9D342C), Color(0xFF4A1518), Color(0xFFF2D7A2), Color(0xFFC45A3C)),
    "gold" to FishTone(Color(0xFFFFF1C2), Color(0xFFC9973A), Color(0xFF6A4A16), Color(0xFFFFF6D8), Color(0xFFE2B657)),
    "jade" to FishTone(Color(0xFFD7F3E4), Color(0xFF2F8F72), Color(0xFF12382C), Color(0xFFE8FFF4), Color(0xFF3CB890)),
    "ink" to FishTone(Color(0xFF4A4A52), Color(0xFF16161A), Color(0xFF050506), Color(0xFFD4B06A), Color(0xFF2A2A30)),
    "sakura" to FishTone(Color(0xFFFFE4EC), Color(0xFFE7A0B4), Color(0xFF8A4A5C), Color(0xFFFFF0F4), Color(0xFFF0B4C4)),
    "cyber" to FishTone(Color(0xFFB8FFF6), Color(0xFF16485A), Color(0xFF081018), Color(0xFF5CFFE0), Color(0xFF2EE6FF))
)

@Composable
fun WoodenFish(
    skin: String,
    scene: String,
    hitToken: Int,
    particles: Boolean,
    onKnock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tone = tones[skin] ?: tones.getValue("lacquer")
    val knock by rememberUpdatedState(onKnock)
    val press = remember { androidx.compose.animation.core.Animatable(1f) }
    val mallet = remember { androidx.compose.animation.core.Animatable(0f) }
    val drift by rememberInfiniteTransition(label = "weather").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "drift"
    )
    LaunchedEffect(hitToken) {
        if (hitToken == 0) return@LaunchedEffect
        press.snapTo(0.92f)
        press.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 520f))
    }
    LaunchedEffect(hitToken) {
        if (hitToken == 0) return@LaunchedEffect
        mallet.snapTo(0f)
        mallet.animateTo(1f, tween(220))
    }
    Canvas(
        modifier
            .fillMaxSize()
            .semantics { contentDescription = "敲木鱼" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    knock()
                }
            }
    ) {
        val width = size.width
        val height = size.height
        val cx = width * 0.48f
        val cy = height * 0.58f
        val rx = min(width, height) * 0.24f * press.value
        val ry = rx * 0.78f
        if (scene == "rain" || scene == "snow") {
            val flake = scene == "snow"
            repeat(16) { index ->
                val column = (index * 97 % 100) / 100f
                val speed = 0.55f + (index % 5) * 0.1f
                val y = ((drift * speed + index * 0.07f) % 1f) * height
                val x = column * width
                if (flake) {
                    drawCircle(Color.White.copy(alpha = 0.45f), radius = 2.2f, center = Offset(x, y))
                } else {
                    drawLine(
                        Color(0xFFB7C9D6).copy(alpha = 0.35f),
                        start = Offset(x, y),
                        end = Offset(x - 6f, y + 16f),
                        strokeWidth = 1.4f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        drawCircle(Color.Black.copy(alpha = 0.28f), radius = rx * 2.15f, center = Offset(cx, cy))
        drawCircle(tone.glow.copy(alpha = 0.22f), radius = rx * 1.7f, center = Offset(cx, cy))
        drawOval(
            color = tone.shadow.copy(alpha = 0.5f),
            topLeft = Offset(cx - rx * 1.2f, cy + ry * 0.78f),
            size = Size(rx * 2.4f, ry * 0.38f)
        )
        drawOval(tone.body, topLeft = Offset(cx - rx, cy - ry), size = Size(rx * 2, ry * 2))
        drawOval(
            tone.shadow.copy(alpha = 0.45f),
            topLeft = Offset(cx - rx * 0.55f, cy - ry * 0.05f),
            size = Size(rx * 1.15f, ry * 0.95f)
        )
        drawOval(
            tone.highlight.copy(alpha = 0.7f),
            topLeft = Offset(cx - rx * 0.62f, cy - ry * 0.72f),
            size = Size(rx * 0.72f, ry * 0.36f)
        )
        drawOval(
            color = tone.line.copy(alpha = 0.85f),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2, ry * 2),
            style = Stroke(width = rx * 0.035f)
        )
        drawArc(
            color = tone.shadow,
            startAngle = 18f,
            sweepAngle = 78f,
            useCenter = false,
            topLeft = Offset(cx - rx * 0.05f, cy - ry * 0.15f),
            size = Size(rx * 0.95f, ry * 0.72f),
            style = Stroke(width = rx * 0.055f, cap = StrokeCap.Round)
        )
        if (particles && hitToken > 0) {
            val life = mallet.value
            repeat(8) { index ->
                val angle = Math.toRadians((index * 45.0) + (hitToken % 5) * 6.0)
                val dist = rx * (0.35f + life * 1.15f)
                drawCircle(
                    color = tone.line.copy(alpha = (1f - life).coerceIn(0f, 1f)),
                    radius = rx * 0.04f,
                    center = Offset(
                        cx + cos(angle).toFloat() * dist,
                        cy + sin(angle).toFloat() * dist * 0.72f
                    )
                )
            }
        }
        val swing = mallet.value
        val angle = if (swing < 0.35f) {
            -36f + (46f * swing / 0.35f)
        } else {
            10f - (36f * (swing - 0.35f) / 0.65f)
        }
        rotate(angle, pivot = Offset(cx + rx * 0.15f, cy - ry * 0.05f)) {
            drawLine(
                color = Color(0xFF8A5A32),
                start = Offset(cx + rx * 0.15f, cy - ry * 0.05f),
                end = Offset(cx + rx * 1.25f, cy - ry * 1.25f),
                strokeWidth = rx * 0.07f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = tone.line,
                radius = rx * 0.16f,
                center = Offset(cx + rx * 0.15f, cy - ry * 0.05f)
            )
        }
    }
}
