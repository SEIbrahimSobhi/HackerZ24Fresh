package com.example.hackerz24.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.hackerz24.data.SessionRepository
import com.example.hackerz24.model.CapturedSession
import com.example.hackerz24.vpn.CaptureVpnController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HackerZ24ViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = SessionRepository(app); private val vpn = CaptureVpnController(app)

    data class Ui(
        val sessions: List<CapturedSession> = emptyList(),
        val chromeSkin: Boolean = false,         // ChromeSkin mode for WHOLE app
        val cameraGranted: Boolean = false,
        val vpnActive: Boolean = false,
        val message: String? = null
    )

    private val _state = MutableStateFlow(Ui()); val state: StateFlow<Ui> = _state
    val target = "https://student.metmans.edu.eg"

    init { _state.update { it.copy(sessions = repo.load()) } }

    fun toggleChromeSkin() = _state.update { it.copy(chromeSkin = !it.chromeSkin) }
    fun onCameraPermission(granted: Boolean) = _state.update { it.copy(cameraGranted = granted) }
    fun clearMessage() = _state.update { it.copy(message = null) }

    fun requestVpn(launchConsent: (Intent) -> Unit) { vpn.prepareIntent()?.let { launchConsent(it) } ?: startVpn() }
    fun startVpn() { vpn.start(); _state.update { it.copy(vpnActive = true, message = "VPN الالتقاط شغّال") }; vpn.openChrome("$target/login") }
    fun stopVpn() { vpn.stop(); _state.update { it.copy(vpnActive = false) } }
    fun openChrome() = vpn.openChrome("$target/login")
    fun exportCa(): String { vpn.exportCaPem(); return "شهادة CA جاهزة" }

    fun addSession(s: CapturedSession) = viewModelScope.launch {
        val merged = (_state.value.sessions.filterNot { it.site == s.site && it.deviceKey == s.deviceKey && it.deviceId == s.deviceId } + s).sortedByDescending { it.capturedAtMillis }
        _state.update { it.copy(sessions = merged, message = "تم التقاط جلسة من ${s.site}") }; repo.save(merged)
    }
    fun deleteSession(id: String) { _state.update { it.copy(sessions = it.sessions.filterNot { s -> s.id == id }) }; repo.save(_state.value.sessions) }
}
