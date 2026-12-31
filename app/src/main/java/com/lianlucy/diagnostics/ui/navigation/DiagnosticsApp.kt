package com.lianlucy.diagnostics.ui.navigation

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lianlucy.diagnostics.data.repository.DiagnosticsRepository
import com.lianlucy.diagnostics.ui.screens.DashboardScreen
import com.lianlucy.diagnostics.ui.screens.DashboardViewModel
import com.lianlucy.diagnostics.ui.screens.PermissionsScreen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation

private enum class AppDestination {
    DASHBOARD,
    PERMISSIONS,
}

@Composable
fun DiagnosticsApp(
    repository: DiagnosticsRepository,
) {
    val dashboardViewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModel.factory(repository),
    )
    val uiState by dashboardViewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.DASHBOARD) }
    var backGestureProgress by remember { mutableFloatStateOf(0f) }

    // Stop 3-second polling whenever the UI leaves the STARTED lifecycle state (e.g. backgrounded).
    LaunchedEffect(lifecycleOwner, dashboardViewModel) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            try {
                dashboardViewModel.setForegroundActive(true)
                awaitCancellation()
            } finally {
                dashboardViewModel.setForegroundActive(false)
            }
        }
    }

    // Keep predictive back disabled on the root DASHBOARD screen so the system back-to-home animation works.
    // PredictiveBackHandler also handles non-gesture back button presses on API 26-36 via OnBackPressedCallback.
    val onPermissionsScreen = currentDestination == AppDestination.PERMISSIONS
    PredictiveBackHandler(enabled = onPermissionsScreen) { progress ->
        try {
            progress.collect { backEvent ->
                backGestureProgress = backEvent.progress.coerceIn(0f, 1f)
            }
            backGestureProgress = 0f
            currentDestination = AppDestination.DASHBOARD
        } catch (cancelled: CancellationException) {
            backGestureProgress = 0f
            throw cancelled
        }
    }

    when (currentDestination) {
        AppDestination.DASHBOARD -> DashboardScreen(
            uiState = uiState,
            onSelectCategory = dashboardViewModel::selectCategory,
            onRefreshNow = dashboardViewModel::refreshNow,
            onToggleAutoRefresh = dashboardViewModel::toggleAutoRefresh,
            onOpenPermissions = {
                backGestureProgress = 0f
                currentDestination = AppDestination.PERMISSIONS
            },
        )

        AppDestination.PERMISSIONS -> Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val scale = 1f - (0.06f * backGestureProgress)
                    scaleX = scale
                    scaleY = scale
                    translationX = 48f * backGestureProgress
                    alpha = 1f - (0.12f * backGestureProgress)
                },
        ) {
            PermissionsScreen(
                onBack = {
                    backGestureProgress = 0f
                    currentDestination = AppDestination.DASHBOARD
                },
                onPermissionChanged = dashboardViewModel::refreshNow,
            )
        }
    }
}
