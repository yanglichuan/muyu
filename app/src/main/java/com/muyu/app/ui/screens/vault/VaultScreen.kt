package com.muyu.app.ui.screens.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muyu.app.domain.model.CatalogItem
import com.muyu.app.domain.model.MuyuLogic
import com.muyu.app.domain.model.MuyuState
import com.muyu.app.ui.MuyuViewModel
import com.muyu.app.ui.components.PageHeading
import com.muyu.app.ui.components.TempleCard
import com.muyu.app.ui.components.swatchColor
import com.muyu.app.ui.theme.LocalAppColors

@Composable
fun VaultScreen(viewModel: MuyuViewModel) {
    val colors = LocalAppColors.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { PageHeading("宝库", "结余 ${MuyuLogic.formatNum(state.merit)}。请回来的东西，马上就能用。") }
        section("木鱼", MuyuLogic.SKINS, state, viewModel)
        section("殿堂", MuyuLogic.SCENES, state, viewModel)
        section("声音", MuyuLogic.SOUNDS, state, viewModel)
        section("助手", MuyuLogic.AUTOS, state, viewModel)
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.section(
    title: String,
    catalog: List<CatalogItem>,
    state: MuyuState,
    viewModel: MuyuViewModel
) {
    item {
        Text(
            text = title,
            color = LocalAppColors.current.accent,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp)
        )
    }
    items(catalog.size, key = { catalog[it].id }) { index ->
        ShopCard(
            item = catalog[index],
            state = state,
            modifier = Modifier.padding(horizontal = 22.dp),
            onBuy = { viewModel.buy(catalog[index].id) },
            onEquip = { viewModel.equip(catalog[index].id) }
        )
    }
}

@Composable
private fun ShopCard(
    item: CatalogItem,
    state: MuyuState,
    onBuy: () -> Unit,
    onEquip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val owned = item.id in state.unlocked
    val equipped = MuyuLogic.isEquipped(state, item)
    val label = when {
        !owned -> "请入 · ${MuyuLogic.formatNum(item.price.toLong())}"
        item.kind == "auto" && equipped -> "歇下"
        item.kind == "auto" -> "请上场"
        equipped -> "使用中"
        else -> "换上"
    }
    TempleCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (item.kind == "skin" || item.kind == "scene") {
                    Spacer(
                        Modifier
                            .padding(end = 10.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(swatchColor(item.kind, item.id))
                    )
                }
                Text(
                    text = item.name,
                    color = colors.inkPrimary,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { if (!owned) onBuy() else if (!equipped || item.kind == "auto") onEquip() },
                    enabled = !owned || item.kind == "auto" || !equipped,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = Color(0xFF2A1C10),
                        disabledContainerColor = colors.elevatedSurface,
                        disabledContentColor = colors.inkMuted
                    )
                ) {
                    Text(label)
                }
            }
            Text(item.blurb, color = colors.inkSecondary, fontSize = 14.sp)
        }
    }
}
