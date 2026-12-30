package com.zabid.adskipper.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zabid.adskipper.data.RuntimeMonitor
import com.zabid.adskipper.data.ServiceRuntimeState
import com.zabid.adskipper.data.SettingsRepository
import com.zabid.adskipper.hyperos.HyperOsHelper
import com.zabid.adskipper.model.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SystemStatus(
    val isAccessibilityEnabled: Boolean = false,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val isHyperOsDevice: Boolean = false
) {
    val isSetupComplete: Boolean
        get() = isAccessibilityEnabled && isIgnoringBatteryOptimizations
}

data class DashboardUiState(
    val settings: AppSettings = AppSettings(),
    val runtime: ServiceRuntimeState = ServiceRuntimeState(),
    val system: SystemStatus = SystemStatus()
)

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository(application.applicationContext)
    private val systemStatusFlow = MutableStateFlow(readSystemStatus())

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.settingsFlow,
        RuntimeMonitor.state,
        systemStatusFlow
    ) { settings, runtime, system ->
        DashboardUiState(
            settings = settings,
            runtime = runtime,
            system = system
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DashboardUiState(system = readSystemStatus())
    )

    fun refreshSystemStatus() {
        systemStatusFlow.value = readSystemStatus()
    }

    fun setMasterEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setMasterEnabled(enabled) }
    }

    fun setMuteAdsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setMuteAdsEnabled(enabled) }
    }

    fun setAutoSkipEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoSkipEnabled(enabled) }
    }

    fun setNoShortsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNoShortsEnabled(enabled) }
    }

    fun setShortsAutoSwipeEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setShortsAutoSwipeEnabled(enabled) }
    }

    fun setSkipDelayMs(delayMs: Long) {
        viewModelScope.launch { repository.setSkipDelayMs(delayMs) }
    }

    fun resetStats() {
        viewModelScope.launch { repository.resetStats() }
    }

    fun clearDiagnostics() {
        RuntimeMonitor.clearEvents()
    }

    private fun readSystemStatus(): SystemStatus {
        val ctx = getApplication<Application>().applicationContext
        return SystemStatus(
            isAccessibilityEnabled = HyperOsHelper.isAccessibilityEnabled(ctx),
            isIgnoringBatteryOptimizations = HyperOsHelper.isIgnoringBatteryOptimizations(ctx),
            isHyperOsDevice = HyperOsHelper.isHyperOsOrMiuiDevice()
        )
    }
}
