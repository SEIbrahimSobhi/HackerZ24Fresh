package com.example.hackerz24.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.net.ProxyInfo
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.example.hackerz24.R
import com.example.hackerz24.core.CaptureState
import com.example.hackerz24.core.LogBus
import com.example.hackerz24.data.SessionRepository
import com.example.hackerz24.model.CapturedSession
import com.example.hackerz24.ui.MainActivity
import java.io.File
import java.io.FileInputStream

/**
 * Foreground service that owns:
 *  - the local HTTPS proxy on 127.0.0.1:8888
 *  - an optional VpnService whose only routed app is Chrome and whose HTTP
 *    proxy points at the local proxy.
 *
 * Android 10+ supports setting an HTTP proxy on a VPN network, and Chrome
 * honours it. That is why no native tun2socks is needed for this design.
 */
class CaptureVpnService : VpnService() {

    private var tun: ParcelFileDescriptor? = null
    private var drainThread: Thread? = null
    private var proxy: MitmProxy? = null
    private var ca: LocalCa? = null

    private var repository: SessionRepository? = null
    private val persistHandler = Handler(Looper.getMainLooper())

    /** Per-run counters shown in the persistent notification. */
    private var capturedCount = 0
    private var lastCaptureKind = ""

    /** Latest capture waiting to be written; bursts are coalesced into one write. */
    @Volatile
    private var pendingPersist: CapturedSession? = null
    private val persistRunnable = Runnable {
        val session = pendingPersist ?: return@Runnable
        pendingPersist = null
        repository?.let { runCatching { it.upsert(session) } }
    }

    override fun onCreate() {
        super.onCreate()
        ca = LocalCa(File(filesDir, "ca"))
        repository = runCatching { SessionRepository.get(this) }.getOrNull()
        proxy = MitmProxy(ca!!) { session ->
            // Show feedback immediately, but write to disk at most every 250 ms
            // so a burst of requests does not thrash the encrypted store.
            CaptureState.emit(session)
            pendingPersist = session
            persistHandler.removeCallbacks(persistRunnable)
            persistHandler.postDelayed(persistRunnable, 250L)
            capturedCount += 1
            lastCaptureKind = when {
                session.deviceKey.isNotBlank() -> "mdk ✅"
                session.cookies.isNotEmpty() -> "كوكيز"
                else -> "بيانات"
            }
            updateNotification()
            LogBus.add(
                "capture",
                "${session.sourceLabel()} · ${session.deviceKey.take(10).ifBlank { "بدون mdk" }}"
            )
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopEverything()
                return START_NOT_STICKY
            }
            else -> {
                if (!startForegroundSafe()) {
                    CaptureState.message.value =
                        "تعذر تشغيل خدمة الالتقاط في الخلفية. أعد فتح التطبيق ثم حاول مرة أخرى."
                    stopEverything()
                    return START_NOT_STICKY
                }
                val port = intent?.getIntExtra(EXTRA_PORT, 8888) ?: 8888
                if (proxy?.start(port) != true) {
                    CaptureState.message.value = "تعذر تشغيل الوكيل المحلي على المنفذ $port"
                    stopEverything()
                    return START_NOT_STICKY
                }
                CaptureState.running.value = true
                CaptureState.proxyPort.value = port
                if (intent?.action != ACTION_PROXY_ONLY) {
                    establishVpn(port)
                } else {
                    CaptureState.vpnActive.value = false
                }
                updateNotification()
            }
        }
        return START_STICKY
    }

    private fun establishVpn(port: Int) {
        if (tun != null) {
            CaptureState.vpnActive.value = true
            updateNotification()
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            CaptureState.message.value =
                "أندرويد 10+ مطلوب لربط VPN تلقائيًا. استخدم «الوكيل فقط» مع إعداد Wi-Fi اليدوي."
            updateNotification()
            return
        }
        val chromeInstalled = runCatching {
            packageManager.getPackageInfo(CHROME_PACKAGE, 0)
        }.isSuccess
        if (!chromeInstalled) {
            CaptureState.message.value = "Chrome غير مثبت على الجهاز."
            updateNotification()
            return
        }

        val builder = Builder()
            .setSession("Hacker Z24")
            .setMtu(1500)
            .addAddress("10.111.0.2", 32)
            .addRoute("0.0.0.0", 0)
            .addDnsServer("1.1.1.1")
            .setBlocking(false)
            .addAllowedApplication(CHROME_PACKAGE)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            builder.setHttpProxy(ProxyInfo.buildDirectProxy("127.0.0.1", port))
        }

        try {
            val descriptor = builder.establish()
            if (descriptor == null) {
                CaptureState.message.value = "لم يمنح النظام إذن VPN. وافق على الطلب ثم أعد المحاولة."
                CaptureState.vpnActive.value = false
                updateNotification()
                return
            }
            tun = descriptor
            CaptureState.vpnActive.value = true
            CaptureState.message.value = "VPN نشط: Chrome يمر عبر الوكيل المحلي"
            startDrain(descriptor)
            updateNotification()
        } catch (t: Throwable) {
            CaptureState.vpnActive.value = false
            CaptureState.message.value = "تعذر تشغيل VPN: ${t.message}"
            LogBus.add("vpn", "establish: ${t.javaClass.simpleName}: ${t.message}")
            updateNotification()
        }
    }

    /**
     * Nothing is routed from the TUN by hand: Chrome is proxied at the HTTP
     * layer. We still drain the descriptor so the system never blocks on it.
     */
    private fun startDrain(descriptor: ParcelFileDescriptor) {
        drainThread = Thread({
            runCatching {
                FileInputStream(descriptor.fileDescriptor).use { input ->
                    val buffer = ByteArray(32_768)
                    while (!Thread.currentThread().isInterrupted) {
                        if (input.read(buffer) < 0) break
                    }
                }
            }
        }, "hz24-tun-drain").apply {
            isDaemon = true
            start()
        }
    }

    private fun startForegroundSafe(): Boolean {
        // buildNotification() also ensures the channel exists.
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    buildNotification(),
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, buildNotification())
            }
            true
        } catch (t: Throwable) {
            LogBus.add("service", "startForeground: ${t.javaClass.simpleName}: ${t.message}")
            false
        }
    }

    /**
     * Ongoing notification with live state: mode, port, capture count and the
     * last captured kind. No mdk value is shown so a locked screen never leaks
     * the binding token.
     */
    private fun buildNotification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "التقاط Hacker Z24",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "حالة الوكيل المحلي والتقاط الجلسات"
                    setShowBadge(false)
                    lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                }
            )
        }

        val port = CaptureState.proxyPort.value
        val mode = when {
            CaptureState.vpnActive.value -> "VPN نشط · Chrome عبر 127.0.0.1:$port"
            CaptureState.running.value -> "الوكيل فقط · اضبط Wi-Fi على 127.0.0.1:$port"
            else -> "غير نشط"
        }
        val captureLine = if (capturedCount == 0) {
            "لم يُلتقط شيء بعد — سجّل الدخول من Chrome"
        } else {
            "التقاطات هذه الجلسة: $capturedCount · آخرها: $lastCaptureKind"
        }
        val title = if (CaptureState.vpnActive.value) {
            "Hacker Z24 · VPN نشط"
        } else if (CaptureState.running.value) {
            "Hacker Z24 · الوكيل يعمل"
        } else {
            "Hacker Z24"
        }

        val open = PendingIntent.getActivity(
            this,
            3,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val chrome = PendingIntent.getActivity(
            this,
            4,
            Intent(Intent.ACTION_VIEW, Uri.parse(TARGET_URL))
                .setPackage(CHROME_PACKAGE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this,
            2,
            Intent(this, CaptureVpnService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText("$mode · $captureLine")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "$mode\n$captureLine\nمحلي فقط — لا يخرج أي شيء من جهازك."
                )
            )
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentIntent(open)
            .addAction(0, "فتح Chrome", chrome)
            .addAction(0, "إيقاف", stop)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    /** Refresh the ongoing notification without recreating the service. */
    private fun updateNotification() {
        if (!CaptureState.running.value) return
        runCatching {
            getSystemService(NotificationManager::class.java)
                .notify(NOTIFICATION_ID, buildNotification())
        }.onFailure {
            LogBus.add("service", "updateNotification: ${it.message}")
        }
    }

    /** Persist any capture still waiting in the debounce window. */
    private fun flushPending() {
        persistHandler.removeCallbacks(persistRunnable)
        val session = pendingPersist ?: return
        pendingPersist = null
        repository?.let { runCatching { it.upsert(session) } }
    }

    private fun stopEverything() {
        flushPending()
        CaptureState.running.value = false
        CaptureState.vpnActive.value = false
        runCatching { proxy?.stop() }
        runCatching { tun?.close() }
        tun = null
        drainThread?.interrupt()
        drainThread = null
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
        stopSelf()
    }

    override fun onRevoke() {
        CaptureState.message.value = "تم إلغاء إذن VPN من النظام"
        stopEverything()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopEverything()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.example.hackerz24.action.STOP"
        const val ACTION_START_VPN = "com.example.hackerz24.action.START_VPN"
        const val ACTION_PROXY_ONLY = "com.example.hackerz24.action.PROXY_ONLY"
        const val EXTRA_PORT = "port"
        const val CHROME_PACKAGE = "com.android.chrome"
        private const val TARGET_URL = "https://student.metmans.edu.eg"
        private const val CHANNEL_ID = "hz24_capture"
        private const val NOTIFICATION_ID = 2401
    }
}
