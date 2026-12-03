package com.example.hackerz24.vpn

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.hackerz24.core.LogBus

class CaptureVpnController(private val context: Context) {

    fun prepare(): Intent? = VpnService.prepare(context)

    fun startVpn(port: Int = 8888) = start(CaptureVpnService.ACTION_START_VPN, port)

    fun startProxyOnly(port: Int = 8888) = start(CaptureVpnService.ACTION_PROXY_ONLY, port)

    private fun start(action: String, port: Int) {
        val intent = Intent(context, CaptureVpnService::class.java)
            .setAction(action)
            .putExtra(CaptureVpnService.EXTRA_PORT, port)
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (t: Throwable) {
            LogBus.add("vpn", "start: ${t.javaClass.simpleName}: ${t.message}")
        }
    }

    fun stop() {
        // stopService is allowed from the background, unlike startService.
        // onDestroy() flushes pending captures and removes the notification.
        val intent = Intent(context, CaptureVpnService::class.java)
        val stopped = runCatching { context.stopService(intent) }.getOrDefault(false)
        if (!stopped) {
            runCatching {
                context.startService(intent.setAction(CaptureVpnService.ACTION_STOP))
            }
        }
    }

    fun openChrome(url: String) {
        val view = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val intent = Intent(view).setPackage(CaptureVpnService.CHROME_PACKAGE)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                context.startActivity(view)
            } catch (t: Throwable) {
                LogBus.add("chrome", "open: ${t.message}")
            }
        }
    }

    fun openExternal(url: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openWifiSettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openSecuritySettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
