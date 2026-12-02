package com.example.hackerz24.vpn

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import java.io.File

/**
 * Built-in MITM VPN (UNVERIFIED scaffold). Capture on external Chrome + in-app WebView.
 * A real Tunnel + TLS-MITM are required to move packets. Local-only. Personal use + permission.
 */
class CaptureVpnService : VpnService() {
    private var tun: ParcelFileDescriptor? = null; private var tunnel: Tunnel? = null; private var ca: LocalCa? = null

    override fun onCreate() { super.onCreate(); LocalCa.registerProvider(); ca = LocalCa(File(filesDir, "ca")).apply { ensureCa() } }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int { if (intent?.action == ACTION_STOP) { stopSelf(); return START_NOT_STICKY }; start(); return START_STICKY }

    private fun start() {
        foreground()
        val fd = Builder().setSession("HackerZ24").setMtu(1500).addAddress("10.242.0.2", 32).addRoute("0.0.0.0", 0)
            .addDnsServer("1.1.1.1").setBlocking(true).addDisallowedApplication(packageName).establish() ?: run { stopSelf(); return }
        tun = fd; tunnel = NativeTunnel().also { it.start(fd, PROXY_PORT, protect = { p -> protect(p) }) }   // TODO(verify)
    }

    private fun foreground() {
        val nm = getSystemService(NotificationManager::class.java); if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel(CH, "Capture", NotificationManager.IMPORTANCE_LOW))
        val n = NotificationCompat.Builder(this, CH).setContentTitle("Hacker Z24").setContentText("VPN الالتقاط نشط — محلي").setSmallIcon(android.R.drawable.ic_lock_lock).setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIF, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED) else startForeground(NOTIF, n)
    }

    override fun onRevoke() { stopAll(); super.onRevoke() }; override fun onDestroy() { stopAll(); super.onDestroy() }
    private fun stopAll() { runCatching { tunnel?.stop() }; runCatching { tun?.close() }; tunnel = null; tun = null }

    companion object { const val ACTION_STOP = "com.example.hackerz24.STOP"; const val PROXY_PORT = 8888; const val CH = "cap"; const val NOTIF = 1 }
}

interface Tunnel { fun start(tunFd: ParcelFileDescriptor, proxyPort: Int, protect: (Int) -> Boolean); fun stop() }
/** TODO(verify): implement with pinned native tun2socks / hev-socks5-tunnel. */
class NativeTunnel : Tunnel { override fun start(tunFd: ParcelFileDescriptor, proxyPort: Int, protect: (Int) -> Boolean) {}; override fun stop() {} }
