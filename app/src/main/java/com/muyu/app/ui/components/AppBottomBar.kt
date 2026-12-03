package com.muyu.app.ui.components

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.muyu.app.ui.navigation.TopLevelDestination
import com.muyu.app.ui.theme.LocalAppColors

/**
 * Material 3 bottom navigation bar synchronized with [TopLevelDestination].
 */
@Composable
fun AppBottomBar(
    currentRoute: String?,
    onNavigate: (TopLevelDestination) -> Unit
) {
    val colors = LocalAppColors.current
    NavigationBar(
        containerColor = colors.cardSurface.copy(alpha = 0.94f)
    ) {
        TopLevelDestination.entries.forEach { destination ->
            val isSelected = currentRoute == destination.route.route
            NavigationBarItem(
                selected = isSelected,
                onClick = { onNavigate(destination) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.accent,
                    selectedTextColor = colors.accent,
                    unselectedIconColor = colors.inkMuted,
                    unselectedTextColor = colors.inkMuted,
                    indicatorColor = colors.accentSoft
                ),
                icon = {
                    Icon(
                        imageVector = if (isSelected) {
                            destination.selectedIcon
                        } else {
                            destination.unselectedIcon
                        },
                        contentDescription = destination.label
                    )
                },
                label = { Text(text = destination.label) }
            )
        }
    }
}
