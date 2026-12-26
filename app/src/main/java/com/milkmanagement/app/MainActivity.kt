package com.milkmanagement.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.milkmanagement.app.ui.AppRoot
import com.milkmanagement.app.ui.components.applyAppLocale
import com.milkmanagement.app.ui.theme.MilkManagerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Apply the saved app language to the framework before any UI (or system
        // dialog like the date picker) is created, so it follows the in-app language.
        runCatching {
            getSharedPreferences("milk_prefs", MODE_PRIVATE)
                .getString("language", null)
                ?.let { applyAppLocale(this, it) }
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                Color.WHITE,
                Color.WHITE,
            ),
            navigationBarStyle = SystemBarStyle.light(
                Color.WHITE,
                Color.WHITE,
            ),
        )
        setContent {
            MilkManagerTheme {
                AppRoot()
            }
        }
    }
}
