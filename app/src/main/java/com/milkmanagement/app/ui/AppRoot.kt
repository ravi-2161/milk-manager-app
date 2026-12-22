package com.milkmanagement.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.LocalLanguage
import com.milkmanagement.app.ui.screens.BillCaptureScreen
import com.milkmanagement.app.ui.screens.ConsumersScreen
import com.milkmanagement.app.ui.screens.DashboardScreen
import com.milkmanagement.app.ui.screens.LanguageScreen
import com.milkmanagement.app.ui.screens.MilkEntryScreen
import com.milkmanagement.app.ui.screens.PaymentsScreen
import com.milkmanagement.app.ui.screens.ProfileScreen
import com.milkmanagement.app.ui.screens.RecordsScreen
import com.milkmanagement.app.ui.screens.ReportsScreen
import com.milkmanagement.app.ui.screens.SettingsScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(viewModel: MainViewModel) {
    val language by viewModel.language.collectAsState()

    if (language == null) {
        CompositionLocalProvider(LocalLanguage provides "en") {
            LanguageScreen(onPick = viewModel::setLanguage)
        }
        return
    }

    CompositionLocalProvider(LocalLanguage provides language!!) {
        val snackbarHostState = remember { SnackbarHostState() }
        val message by viewModel.message.collectAsState()
        LaunchedEffect(message) {
            val text = message
            if (text != null) {
                snackbarHostState.showSnackbar(text)
                viewModel.clearMessage()
            }
        }

        var route by remember { mutableStateOf("dashboard") }
        var profileId by remember { mutableLongStateOf(-1L) }

        fun navigate(target: String, id: Long = -1L) {
            route = target
            profileId = id
        }

        BackHandler(enabled = route != "dashboard") {
            navigate(if (route == "profile") "consumers" else "dashboard")
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (route != "dashboard") {
                    TopAppBar(
                        title = { Text(routeTitle(route)) },
                        navigationIcon = {
                            IconButton(onClick = {
                                navigate(if (route == "profile") "consumers" else "dashboard")
                            }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                        ),
                    )
                }
            },
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when (route) {
                    "consumers" -> ConsumersScreen(
                        viewModel = viewModel,
                        onOpenProfile = { navigate("profile", it) },
                    )
                    "profile" -> ProfileScreen(
                        viewModel = viewModel,
                        consumerId = profileId,
                        onBack = { navigate("consumers") },
                    )
                    "entry" -> MilkEntryScreen(viewModel)
                    "bill" -> BillCaptureScreen(viewModel, onSaved = { navigate("records") })
                    "records" -> RecordsScreen(viewModel)
                    "payments" -> PaymentsScreen(viewModel)
                    "reports" -> ReportsScreen(viewModel)
                    "settings" -> SettingsScreen(viewModel)
                    else -> DashboardScreen(
                        viewModel = viewModel,
                        onOpen = { navigate(it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun routeTitle(route: String): String = when (route) {
    "consumers" -> L("Members", "உறுப்பினர்கள்")
    "profile" -> L("Member Profile", "உறுப்பினர் விவரம்")
    "entry" -> L("Milk Entry", "பால் பதிவு")
    "bill" -> L("Scan Milk Bill", "பால் பில் ஸ்கேன்")
    "records" -> L("Milk Records", "பால் பதிவுகள்")
    "payments" -> L("Payments", "பணம் செலுத்துதல்")
    "reports" -> L("Reports", "அறிக்கைகள்")
    "settings" -> L("Settings", "அமைப்புகள்")
    else -> ""
}
