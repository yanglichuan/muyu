package com.muyu.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muyu.app.ui.theme.LocalAppColors

fun sceneBrush(scene: String): Brush {
    val colors = when (scene) {
        "dawn" -> listOf(Color(0xFF5C342C), Color(0xFFC4846A), Color(0xFF140E0C))
        "rain" -> listOf(Color(0xFF1A2830), Color(0xFF243844), Color(0xFF0C1216))
        "snow" -> listOf(Color(0xFF243044), Color(0xFF3C4C60), Color(0xFF10141C))
        "void" -> listOf(Color(0xFF070605), Color(0xFF070605))
        else -> listOf(Color(0xFF1A120F), Color(0xFF120E0C), Color(0xFF070605))
    }
    return Brush.verticalGradient(colors)
}

fun swatchColor(kind: String, id: String): Color {
    return when (kind) {
        "scene" -> when (id) {
            "dawn" -> Color(0xFFC4846A)
            "rain" -> Color(0xFF6E8C9A)
            "snow" -> Color(0xFFD5DEE8)
            "void" -> Color(0xFF1A1816)
            else -> Color(0xFF2A2118)
        }
        else -> when (id) {
            "gold" -> Color(0xFFE2B657)
            "jade" -> Color(0xFF3CB890)
            "ink" -> Color(0xFF2A2A30)
            "sakura" -> Color(0xFFE7A0B4)
            "cyber" -> Color(0xFF2EE6FF)
            else -> Color(0xFF9D342C)
        }
    }
}

@Composable
fun PageHeading(title: String, subtitle: String, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    Column(modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
        Text(
            text = title,
            color = colors.inkPrimary,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp
        )
        Text(
            text = subtitle,
            color = colors.inkSecondary,
            fontSize = 14.sp,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
fun TempleCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit
) {
    val colors = LocalAppColors.current
    Box(
        modifier
            .fillMaxWidth()
            .background(colors.cardSurface.copy(alpha = 0.92f), RoundedCornerShape(18.dp))
            .border(1.dp, colors.cardBorder, RoundedCornerShape(18.dp))
            .padding(contentPadding)
    ) {
        content()
    }
}
