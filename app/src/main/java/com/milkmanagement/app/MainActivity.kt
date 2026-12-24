package com.milkmanagement.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.milkmanagement.app.ui.AppRoot
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.theme.MilkManagerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                val viewModel: MainViewModel =
                    viewModel(factory = MainViewModel.factory(applicationContext))
                AppRoot(viewModel)
            }
        }
    }
}
