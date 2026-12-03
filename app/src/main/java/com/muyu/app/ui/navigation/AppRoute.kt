package com.muyu.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.ui.graphics.vector.ImageVector

sealed class AppRoute(val route: String) {
    data object Altar : AppRoute("altar")
    data object Practice : AppRoute("practice")
    data object Vault : AppRoute("vault")
    data object Book : AppRoute("book")
}

enum class TopLevelDestination(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    ALTAR(AppRoute.Altar, "道场", Icons.Filled.Spa, Icons.Outlined.Spa),
    PRACTICE(AppRoute.Practice, "功课", Icons.Filled.MusicNote, Icons.Outlined.MusicNote),
    VAULT(AppRoute.Vault, "宝库", Icons.Filled.Diamond, Icons.Outlined.Diamond),
    BOOK(AppRoute.Book, "册子", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook)
}
