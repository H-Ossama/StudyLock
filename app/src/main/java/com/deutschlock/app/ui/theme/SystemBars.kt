package com.deutschlock.app.ui.theme

import android.graphics.Color
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat

/**
 * Keeps system bar icons visible against the app's effective canvas, independent of the
 * phone's light/dark appearance. Light surfaces get dark icons; dark and AMOLED surfaces get
 * light icons. Bars are transparent so edge-to-edge content or the window background shows
 * through behind them.
 */
@Composable
fun ApplySystemBarAppearance(window: Window, darkCanvas: Boolean) {
    SideEffect {
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !darkCanvas
            isAppearanceLightNavigationBars = !darkCanvas
        }
    }
}
