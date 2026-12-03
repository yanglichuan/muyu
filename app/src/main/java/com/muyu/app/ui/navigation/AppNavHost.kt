package com.muyu.app.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.muyu.app.core.common.appViewModelFactory
import com.muyu.app.core.di.AppContainer
import com.muyu.app.ui.MuyuViewModel
import com.muyu.app.ui.components.AppBottomBar
import com.muyu.app.ui.components.sceneBrush
import com.muyu.app.ui.screens.altar.AltarScreen
import com.muyu.app.ui.screens.book.BookScreen
import com.muyu.app.ui.screens.practice.PracticeScreen
import com.muyu.app.ui.screens.vault.VaultScreen
import com.muyu.app.ui.theme.LocalAppColors
import kotlinx.coroutines.delay

@Composable
fun AppNavHost(
    appContainer: AppContainer,
    navController: NavHostController = rememberNavController()
) {
    val viewModel: MuyuViewModel = viewModel(
        factory = appViewModelFactory {
            MuyuViewModel(appContainer.muyuRepository, appContainer.knockPlayer)
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val colors = LocalAppColors.current

    Box(Modifier.fillMaxSize().background(sceneBrush(state.scene))) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                AppBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = { destination ->
                        navController.navigate(destination.route.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = AppRoute.Altar.route,
                modifier = Modifier.padding(innerPadding).statusBarsPadding()
            ) {
                composable(AppRoute.Altar.route) { AltarScreen(viewModel) }
                composable(AppRoute.Practice.route) { PracticeScreen(viewModel) }
                composable(AppRoute.Vault.route) { VaultScreen(viewModel) }
                composable(AppRoute.Book.route) { BookScreen(viewModel) }
            }
        }
        TempleToast(
            viewModel = viewModel,
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp)
        )
    }
}

@Composable
private fun TempleToast(viewModel: MuyuViewModel, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(viewModel) {
        viewModel.toasts.collect { next ->
            message = next
            delay(1700)
            if (message == next) message = null
        }
    }
    AnimatedVisibility(
        visible = message != null,
        modifier = modifier,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut()
    ) {
        Text(
            text = message.orEmpty(),
            color = colors.inkPrimary,
            modifier = Modifier
                .background(colors.cardSurface, RoundedCornerShape(999.dp))
                .border(1.dp, colors.accent, RoundedCornerShape(999.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}
