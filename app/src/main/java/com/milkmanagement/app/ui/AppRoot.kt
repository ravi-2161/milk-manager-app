package com.milkmanagement.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.milkmanagement.app.ui.components.DairyBottomNav
import com.milkmanagement.app.ui.components.LocalLanguage
import com.milkmanagement.app.ui.screens.ConsumersScreen
import com.milkmanagement.app.ui.screens.DashboardScreen
import com.milkmanagement.app.ui.screens.DocumentsScreen
import com.milkmanagement.app.ui.screens.LanguageScreen
import com.milkmanagement.app.ui.screens.MilkEntryDraft
import com.milkmanagement.app.ui.screens.MilkEntryScreen
import com.milkmanagement.app.ui.screens.PaymentsScreen
import com.milkmanagement.app.ui.screens.ProfileScreen
import com.milkmanagement.app.ui.screens.RecordsScreen
import com.milkmanagement.app.ui.screens.ReportsScreen
import com.milkmanagement.app.ui.screens.SettingsScreen
import com.milkmanagement.app.ui.screens.VerifyMilkDetailsScreen
import com.milkmanagement.app.ui.theme.DfSurface
import com.milkmanagement.app.ui.theme.DfSurfaceLowest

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

        val mainRoutes = listOf("dashboard", "consumers", "documents", "reports", "settings")
        var route by remember { mutableStateOf("dashboard") }
        var dockPage by remember { mutableIntStateOf(0) }
        val pagerState = rememberPagerState(initialPage = 0, pageCount = { mainRoutes.size })
        LaunchedEffect(pagerState.currentPage) {
            val page = pagerState.currentPage
            dockPage = page
            if (route in mainRoutes && route != mainRoutes[page]) route = mainRoutes[page]
        }
        LaunchedEffect(dockPage) {
            if (pagerState.currentPage != dockPage) pagerState.animateScrollToPage(dockPage)
        }

        var profileId by remember { mutableLongStateOf(-1L) }
        var docMemberId by remember { mutableLongStateOf(-1L) }
        var milkDraft by remember { mutableStateOf(MilkEntryDraft()) }

        // Bottom dock navigation is present on every page.
        val showBottomNav = true

        fun navigate(target: String, id: Long = -1L) {
            val resolved = if (target == "bill") "entry" else target
            when (resolved) {
                "profile" -> if (id > 0) profileId = id
                "documents" -> if (id > 0) docMemberId = id
                "entry" -> if (route != "verify") milkDraft = MilkEntryDraft()
            }
            val pageForRoute = when (resolved) {
                "consumers", "profile" -> 1
                "documents" -> 2
                "reports" -> 3
                "settings", "records", "payments" -> 4
                else -> 0
            }
            dockPage = pageForRoute
            route = resolved
        }

        fun goBack() {
            when (route) {
                "verify" -> route = "entry"
                "entry" -> {
                    milkDraft = MilkEntryDraft()
                    route = "dashboard"
                }
                "profile" -> route = "consumers"
                "records", "payments" -> route = "settings"
                else -> route = "dashboard"
            }
        }

        BackHandler(enabled = route != "dashboard") {
            goBack()
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DfSurfaceLowest)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(DfSurface),
            ) {
                if (route in mainRoutes) {
                    // Slide horizontally between the five main dock pages.
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        when (mainRoutes[page]) {
                            "consumers" -> ConsumersScreen(
                                viewModel = viewModel,
                                onOpenProfile = { navigate("profile", it) },
                            )
                            "documents" -> DocumentsScreen(
                                viewModel = viewModel,
                                initialMemberId = docMemberId,
                            )
                            "reports" -> ReportsScreen(viewModel)
                            "settings" -> SettingsScreen(
                                viewModel = viewModel,
                                onBack = { navigate("dashboard") },
                                onOpen = { navigate(it) },
                            )
                            else -> DashboardScreen(
                                viewModel = viewModel,
                                onOpen = { navigate(it) },
                            )
                        }
                    }
                } else {
                    when (route) {
                        "profile" -> ProfileScreen(
                            viewModel = viewModel,
                            consumerId = profileId,
                            onBack = { navigate("consumers") },
                            onOpenStatement = { navigate("documents", it) },
                        )
                        "entry" -> MilkEntryScreen(
                            viewModel = viewModel,
                            initialDraft = milkDraft,
                            onBack = {
                                milkDraft = MilkEntryDraft()
                                navigate("dashboard")
                            },
                            onVerify = { draft ->
                                milkDraft = draft
                                route = "verify"
                            },
                        )
                        "verify" -> VerifyMilkDetailsScreen(
                            viewModel = viewModel,
                            draft = milkDraft,
                            onBack = { route = "entry" },
                            onRetake = {
                                milkDraft = milkDraft.copy(
                                    photoPath = null,
                                    photoName = null,
                                    ocrText = "",
                                )
                                route = "entry"
                            },
                            onAddAnother = {
                                milkDraft = MilkEntryDraft()
                                route = "entry"
                            },
                            onGoHome = {
                                milkDraft = MilkEntryDraft()
                                navigate("dashboard")
                            },
                        )
                        "records" -> RecordsScreen(
                            viewModel = viewModel,
                            onBack = { navigate("settings") },
                        )
                        "payments" -> PaymentsScreen(
                            viewModel = viewModel,
                            onBack = { navigate("settings") },
                        )
                        else -> DashboardScreen(
                            viewModel = viewModel,
                            onOpen = { navigate(it) },
                        )
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 84.dp),
                )
            }

            if (showBottomNav) {
                DairyBottomNav(
                    currentRoute = route,
                    onSelect = { target -> navigate(target) },
                )
            }
        }
    }
}
