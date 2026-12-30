package com.zabid.adskipper.data

import com.zabid.adskipper.model.DiagnosticEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ServiceRuntimeState(
    val isServiceConnected: Boolean = false,
    val activeStatusLabel: String = "Waiting for YouTube",
    val isMutedByUs: Boolean = false,
    val recentEvents: List<DiagnosticEvent> = emptyList()
)

object RuntimeMonitor {
    private const val MAX_EVENTS = 20

    private val _state = MutableStateFlow(ServiceRuntimeState())
    val state: StateFlow<ServiceRuntimeState> = _state.asStateFlow()

    fun setServiceConnected(connected: Boolean) {
        _state.update {
            it.copy(
                isServiceConnected = connected,
                activeStatusLabel = if (connected) "Watching YouTube" else "Accessibility Off",
                isMutedByUs = if (connected) it.isMutedByUs else false
            )
        }
    }

    fun updateStatus(label: String, mutedByUs: Boolean) {
        _state.update {
            it.copy(
                activeStatusLabel = label,
                isMutedByUs = mutedByUs
            )
        }
    }

    fun logEvent(
        category: String,
        message: String,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        val entry = DiagnosticEvent(
            timestampMs = timestampMs,
            category = category,
            message = message
        )
        _state.update { current ->
            val updated = (listOf(entry) + current.recentEvents).take(MAX_EVENTS)
            current.copy(recentEvents = updated)
        }
    }

    fun clearEvents() {
        _state.update { it.copy(recentEvents = emptyList()) }
    }
}
