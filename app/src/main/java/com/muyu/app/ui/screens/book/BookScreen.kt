package com.muyu.app.ui.screens.book

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muyu.app.domain.model.MuyuLogic
import com.muyu.app.ui.MuyuViewModel
import com.muyu.app.ui.components.PageHeading
import com.muyu.app.ui.components.TempleCard
import com.muyu.app.ui.theme.LocalAppColors

@Composable
fun BookScreen(viewModel: MuyuViewModel) {
    val colors = LocalAppColors.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val wishError by viewModel.wishError.collectAsStateWithLifecycle()
    var wishText by remember { mutableStateOf("") }
    var confirmReset by remember { mutableStateOf(false) }
    val now = System.currentTimeMillis()
    val preview = MuyuLogic.signinPreview(state, now)
    val rows = MuyuLogic.series(state.history, now, 14)
    val peak = rows.maxOf { it.merit }.coerceAtLeast(1L)

    LaunchedEffect(viewModel) {
        viewModel.wishAccepted.collect { wishText = "" }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = colors.cardSurface,
            titleContentColor = colors.inkPrimary,
            textContentColor = colors.inkSecondary,
            title = { Text("合上账本", fontFamily = FontFamily.Serif) },
            text = { Text("功德、愿望和已经请回来的东西都会清空。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    viewModel.reset()
                }) { Text("清空") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("留下") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PageHeading(
                "册子",
                "来了 ${MuyuLogic.daysSince(state.createdAt, now)} 天。最高连击 ${state.bestCombo}。"
            )
        }
        item {
            Button(
                onClick = viewModel::claimSignin,
                enabled = preview.available,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = Color(0xFF2A1C10),
                    disabledContainerColor = colors.elevatedSurface,
                    disabledContentColor = colors.inkMuted
                )
            ) {
                Text(if (preview.available) "领今日香 · +${preview.reward}" else "今日香已领")
            }
        }
        item {
            Column(Modifier.padding(horizontal = 22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Stat("累计功德", MuyuLogic.formatNum(state.lifetime), Modifier.weight(1f))
                    Stat("结余", MuyuLogic.formatNum(state.merit), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Stat("敲击", MuyuLogic.formatNum(state.knocks), Modifier.weight(1f))
                    Stat("暴击", MuyuLogic.formatNum(state.crits.toLong()), Modifier.weight(1f))
                }
            }
        }
        item {
            TempleCard(Modifier.padding(horizontal = 22.dp)) {
                Column {
                    Text("近十四日", color = colors.inkPrimary, fontFamily = FontFamily.Serif, fontSize = 16.sp)
                    Box(Modifier.fillMaxWidth().height(84.dp).padding(top = 12.dp)) {
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(colors.cardBorder)
                        )
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            rows.forEach { row ->
                                val fraction = (row.merit.toFloat() / peak.toFloat()).coerceIn(0f, 1f)
                                if (row.merit == 0L) {
                                    Box(Modifier.weight(1f))
                                } else {
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .fillMaxHeight(fraction.coerceAtLeast(0.12f))
                                            .background(colors.accent, RoundedCornerShape(3.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item { SectionTitle("愿望") }
        item {
            Column(Modifier.padding(horizontal = 22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextField(
                    value = wishText,
                    onValueChange = { if (it.length <= 40) wishText = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("写下一个愿望，${MuyuLogic.WISH_COST} 功德") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { viewModel.addWish(wishText) }),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = colors.elevatedSurface,
                        unfocusedContainerColor = colors.elevatedSurface,
                        focusedTextColor = colors.inkPrimary,
                        unfocusedTextColor = colors.inkPrimary,
                        cursorColor = colors.accent,
                        focusedIndicatorColor = colors.accent,
                        unfocusedIndicatorColor = colors.cardBorder
                    )
                )
                if (wishError.isNotEmpty()) Text(wishError, color = colors.danger, fontSize = 13.sp)
                Button(
                    onClick = { viewModel.addWish(wishText) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentSoft,
                        contentColor = colors.accent
                    )
                ) { Text("许愿") }
                if (state.wishes.isEmpty()) {
                    Text("还没有愿望。", color = colors.inkMuted)
                }
                state.wishes.forEach { wish ->
                    TempleCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = wish.text,
                                color = if (wish.done) colors.inkMuted else colors.inkPrimary,
                                textDecoration = if (wish.done) TextDecoration.LineThrough else null,
                                modifier = Modifier.weight(1f)
                            )
                            if (!wish.done) {
                                TextButton(onClick = { viewModel.fulfillWish(wish.id) }) { Text("还愿") }
                            } else {
                                Text("已还", color = colors.inkMuted, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
        item { SectionTitle("成就") }
        items(MuyuLogic.achievementDefs().size) { index ->
            val item = MuyuLogic.achievementDefs()[index]
            val owned = item.id in state.achievements
            TempleCard(Modifier.padding(horizontal = 22.dp)) {
                Column {
                    Text(
                        item.name,
                        color = if (owned) colors.accent else colors.inkMuted,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold
                    )
                    Text(item.desc, color = colors.inkSecondary, fontSize = 13.sp)
                }
            }
        }
        item { SectionTitle("殿里的习惯") }
        item {
            Column(Modifier.padding(horizontal = 22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TempleCard {
                    Column {
                        Text("音量", color = colors.inkPrimary)
                        Slider(value = state.volume.toFloat(), onValueChange = viewModel::setVolume)
                    }
                }
                ToggleRow("震动", state.haptic, viewModel::setHaptic)
                ToggleRow("敲击星点", state.particles, viewModel::setParticles)
                ToggleRow("静音", state.mute, viewModel::setMute)
                Button(
                    onClick = { confirmReset = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.elevatedSurface,
                        contentColor = colors.danger
                    )
                ) { Text("合上账本") }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    TempleCard(modifier) {
        Column {
            Text(label, color = colors.inkMuted, fontSize = 12.sp)
            Text(value, color = colors.inkPrimary, fontFamily = FontFamily.Serif, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = LocalAppColors.current.accent,
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp)
    )
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = LocalAppColors.current
    TempleCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = colors.inkPrimary, modifier = Modifier.weight(1f))
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}
