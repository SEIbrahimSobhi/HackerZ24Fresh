package com.example.hackerz24.core

import com.example.hackerz24.model.CapturedSession
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Shared state between the foreground service and the Compose UI (same process). */
object CaptureState {
    val running = MutableStateFlow(false)
    val vpnActive = MutableStateFlow(false)
    val proxyPort = MutableStateFlow(8888)
    val message = MutableStateFlow<String?>(null)

    private val _sessions = MutableSharedFlow<CapturedSession>(
        replay = 0,
        extraBufferCapacity = 32,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val sessions: SharedFlow<CapturedSession> = _sessions.asSharedFlow()

    fun emit(session: CapturedSession) {
        _sessions.tryEmit(session)
    }

    fun reset() {
        running.value = false
        vpnActive.value = false
    }
}
