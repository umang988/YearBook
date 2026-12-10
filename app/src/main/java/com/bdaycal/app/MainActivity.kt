package com.bdaycal.app

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bdaycal.app.data.ThemeMode
import com.bdaycal.app.ui.BdayViewModel
import com.bdaycal.app.ui.BirthdaysApp
import com.bdaycal.app.ui.theme.BirthdaysTheme
import com.bdaycal.app.ui.theme.DarkPaper
import com.bdaycal.app.ui.theme.LightPaper

class MainActivity : ComponentActivity() {
    private val vm: BdayViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val mode by vm.theme.collectAsStateWithLifecycle()
            val dark = when (mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            DisposableEffect(dark) {
                matchWindowTo(dark)
                onDispose {}
            }
            BirthdaysTheme(darkTheme = dark) { BirthdaysApp(vm) }
        }
    }

    /**
     * The app's theme can differ from the phone's, so set the status and navigation bar icons
     * (dark on light paper, light on dark) and the window behind the page to match it.
     */
    private fun matchWindowTo(dark: Boolean) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
            // The scrims only show with three-button navigation before Android 10; these are the library's defaults.
            navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { dark },
        )
        window.setBackgroundDrawable(ColorDrawable((if (dark) DarkPaper else LightPaper).page.toArgb()))
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
    }

    private companion object {
        val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
