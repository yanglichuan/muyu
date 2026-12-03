package com.muyu.app

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.muyu.app.domain.model.ThemeMode
import com.muyu.app.ui.navigation.AppNavHost
import com.muyu.app.ui.theme.AppTheme

/**
 * Night-temple host. The ledger decides haptics; the screen stays awake while the hall is open.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val appContainer = (application as MainApplication).container
        setContent {
            AppTheme(themeMode = ThemeMode.DARK) {
                AppNavHost(appContainer = appContainer)
            }
        }
    }
}
