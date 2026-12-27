package com.milkmanagement.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Redo
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import com.milkmanagement.app.data.CenterManager
import com.milkmanagement.app.ui.components.DairyBottomNav
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.LocalLanguage
import com.milkmanagement.app.ui.components.applyAppLocale
import kotlin.math.abs
import com.milkmanagement.app.ui.screens.CenterLoginScreen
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

/** Gates the app behind center login and binds the ViewModel to the signed-in center's database. */
@Composable
fun AppRoot() {
    val context = LocalContext.current
    LaunchedEffect(Unit) { CenterManager.init(context) }
    val ready by CenterManager.ready.collectAsState()
    val accounts by CenterManager.accounts.collectAsState()
    val active by CenterManager.active.collectAsState()

    if (!ready) return
    if (accounts.isEmpty()) {
        CenterLoginScreen(ownerSetup = true)
        return
    }
    val center = active
    if (center == null) {
        CenterLoginScreen(ownerSetup = false)
        return
    }
    key(center.id) {
        val viewModel: MainViewModel = viewModel(
            factory = MainViewModel.factory(context, center),
        )
        AppContent(viewModel)
    }
}

/** Only the active route is composed at a time — avoids running all five heavy screens in parallel. */
@Composable
private fun AppContent(viewModel: MainViewModel) {
    val language by viewModel.language.collectAsState()
    val context = LocalContext.current

    if (language == null) {
        CompositionLocalProvider(LocalLanguage provides "en") {
            LanguageScreen(onPick = viewModel::setLanguage)
        }
        return
    }

    // Keep the framework locale in step with the chosen language (date picker, etc.).
    LaunchedEffect(language) { applyAppLocale(context, language ?: "en") }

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
        var docMemberId by remember { mutableLongStateOf(-1L) }
        var milkDraft by remember { mutableStateOf(MilkEntryDraft()) }

        fun navigate(target: String, id: Long = -1L) {
            val resolved = if (target == "bill") "entry" else target
            when (resolved) {
                "profile" -> if (id > 0) profileId = id
                "documents" -> if (id > 0) docMemberId = id
                "entry" -> if (route != "verify") milkDraft = MilkEntryDraft()
            }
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

        // Stable callbacks keep child screens from being invalidated by AppRoot state changes.
        val onOpen: (String) -> Unit = remember(viewModel) { { target -> navigate(target) } }
        val onOpenProfile: (Long) -> Unit = remember(viewModel) { { id -> navigate("profile", id) } }
        val onBackToConsumers: () -> Unit = remember(viewModel) { { navigate("consumers") } }
        val onOpenStatement: (Long) -> Unit = remember(viewModel) { { id -> navigate("documents", id) } }
        val onBackToSettings: () -> Unit = remember(viewModel) { { navigate("settings") } }

        // Section order for swipe navigation across the bottom dock routes.
        val dockRoutes = remember { listOf("dashboard", "consumers", "documents", "reports", "settings") }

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
                    .background(DfSurface)
                    // Swipe left/right on the page content to move between dock sections.
                    .pointerInput(route) {
                        if (route !in dockRoutes) return@pointerInput
                        var totalDrag = 0f
                        var handled = false
                        detectHorizontalDragGestures { _, dragAmount ->
                            if (handled) return@detectHorizontalDragGestures
                            totalDrag += dragAmount
                            if (abs(totalDrag) > 72f) {
                                handled = true
                                val index = dockRoutes.indexOf(route)
                                val next = if (totalDrag < 0f) index + 1 else index - 1
                                if (next in dockRoutes.indices) navigate(dockRoutes[next])
                            }
                        }
                    },
            ) {
                when (route) {
                    "consumers" -> ConsumersScreen(
                        viewModel = viewModel,
                        onOpenProfile = onOpenProfile,
                    )
                    "documents" -> DocumentsScreen(
                        viewModel = viewModel,
                        initialMemberId = docMemberId,
                    )
                    "reports" -> ReportsScreen(viewModel)
                    "settings" -> SettingsScreen(
                        viewModel = viewModel,
                        onBack = { navigate("dashboard") },
                        onOpen = onOpen,
                    )
                    "profile" -> ProfileScreen(
                        viewModel = viewModel,
                        consumerId = profileId,
                        onBack = onBackToConsumers,
                        onOpenStatement = onOpenStatement,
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
                        onBack = onBackToSettings,
                    )
                    "payments" -> PaymentsScreen(
                        viewModel = viewModel,
                        onBack = onBackToSettings,
                    )
                    else -> DashboardScreen(
                        viewModel = viewModel,
                        onOpen = onOpen,
                    )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 84.dp),
                )

                // Undo / redo for the last saved change (wrong entry, edit or delete).
                val canUndo by viewModel.canUndo.collectAsState()
                val canRedo by viewModel.canRedo.collectAsState()
                if (canUndo || canRedo) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 96.dp)
                            .zIndex(10f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (canUndo) {
                            UndoRedoButton(
                                icon = Icons.Outlined.Undo,
                                contentDescription = L("Undo last save", "கடைசி சேமிப்பை செயல்தவிர்"),
                                onClick = { viewModel.undoLast() },
                            )
                        }
                        if (canRedo) {
                            UndoRedoButton(
                                icon = Icons.Outlined.Redo,
                                contentDescription = L("Redo", "மீண்டும் செயல்படுத்து"),
                                onClick = { viewModel.redoLast() },
                            )
                        }
                    }
                }
            }

            DairyBottomNav(
                currentRoute = route,
                onSelect = { target -> navigate(target) },
            )
        }
    }
}

/** Small round floating button for undo / redo of the last saved change. */
@Composable
private fun UndoRedoButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(44.dp)
            .background(MaterialTheme.colorScheme.surface, CircleShape),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}
