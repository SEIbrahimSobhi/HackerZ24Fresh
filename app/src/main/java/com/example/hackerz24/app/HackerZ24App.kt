package com.example.hackerz24.app

import android.app.Application
import com.example.hackerz24.core.CrashLog
import com.example.hackerz24.core.LogBus
import com.example.hackerz24.vpn.LocalCa

class HackerZ24App : Application() {
    override fun onCreate() {
        super.onCreate()

        CrashLog.install(this)
        CrashLog.consume(this)?.let { crash ->
            LogBus.add("crash", "آخر انهيار محفوظ:\n$crash")
        }

        runCatching {
            LocalCa.registerProvider()
        }.onFailure {
            LogBus.add("app", "BouncyCastle: ${it.javaClass.simpleName}: ${it.message}")
        }
        // Fail early, not on the first page: touch the encrypted store off the UI path.
        runCatching {
            com.example.hackerz24.data.SessionRepository.get(this)
        }.onFailure {
            LogBus.add("app", "repository: ${it.javaClass.simpleName}: ${it.message}")
        }
    }
}
