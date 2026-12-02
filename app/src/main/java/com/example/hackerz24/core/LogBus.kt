package com.example.hackerz24.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LogEntry(val at: Long, val tag: String, val text: String) {
    fun time(): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(at))
}

/** In-memory diagnostic log. Useful if a device refuses a certificate or a VPN. */
object LogBus {
    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    fun add(tag: String, text: String) {
        _logs.update { (it + LogEntry(System.currentTimeMillis(), tag, text)).takeLast(400) }
    }

    fun clear() {
        _logs.value = emptyList()
    }
}
