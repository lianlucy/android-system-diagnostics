package com.lianlucy.diagnostics.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lianlucy.diagnostics.data.repository.DiagnosticsRepository
import com.lianlucy.diagnostics.ui.screens.DashboardScreen
import com.lianlucy.diagnostics.ui.screens.DashboardViewModel
import com.lianlucy.diagnostics.ui.screens.PermissionsScreen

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
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.DASHBOARD) }

    when (currentDestination) {
        AppDestination.DASHBOARD -> DashboardScreen(
            uiState = uiState,
            onSelectCategory = dashboardViewModel::selectCategory,
            onRefreshNow = dashboardViewModel::refreshNow,
            onToggleAutoRefresh = dashboardViewModel::toggleAutoRefresh,
            onOpenPermissions = { currentDestination = AppDestination.PERMISSIONS },
        )

        AppDestination.PERMISSIONS -> PermissionsScreen(
            onBack = { currentDestination = AppDestination.DASHBOARD },
            onPermissionChanged = dashboardViewModel::refreshNow,
        )
    }
}
