package com.example.hackerz24.ui

import android.Manifest
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.os.SystemClock
import android.app.KeyguardManager
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebViewDatabase
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.hackerz24.capture.CaptureParser
import com.example.hackerz24.core.AppIntegrity
import com.example.hackerz24.core.AppLockPolicy
import com.example.hackerz24.core.CaptureState
import com.example.hackerz24.core.ExportCrypto
import com.example.hackerz24.core.ExportMode
import com.example.hackerz24.core.FileExporter
import com.example.hackerz24.core.ImportParser
import com.example.hackerz24.core.LogBus
import com.example.hackerz24.data.AppPrefs
import com.example.hackerz24.data.SessionRepository
import com.example.hackerz24.model.Annotation
import com.example.hackerz24.model.CapturedSession
import com.example.hackerz24.model.SessionJson
import com.example.hackerz24.session.ApplyDiagnostics
import com.example.hackerz24.session.ApplyReport
import com.example.hackerz24.vpn.CaManager
import com.example.hackerz24.vpn.CaptureVpnController
import com.example.hackerz24.vpn.LocalCa
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HackerZ24ViewModel(app: Application) : AndroidViewModel(app) {

    data class CaUi(
        val subject: String,
        val sha256: String,
        val notAfter: String,
        val pem: String,
        val der: ByteArray
    )

    /** An encrypted export waiting for its password before it can be imported. */
    data class PendingEncryptedImport(
        val text: String,
        val displayName: String,
    )

    data class Ui(
        val sessions: List<CapturedSession> = emptyList(),
        val chromeSkin: Boolean = false,
        val themeMode: Int = -1,
        val cameraGranted: Boolean = false,
        val notificationsGranted: Boolean = true,
        val running: Boolean = false,
        val vpnActive: Boolean = false,
        val proxyPort: Int = 8888,
        val screen: Screen = Screen.Browser,
        val message: String? = null,
        val ca: CaUi? = null,
        val pendingApply: CapturedSession? = null,
        /** "auto", "switch" or "manual"; decides whether the report is shown automatically. */
        val pendingApplyTrigger: String = "manual",
        val applyReport: ApplyReport? = null,
        val busy: Boolean = false,
        // Chrome skin extras
        val bottomOmnibox: Boolean = true,
        val dynamicColor: Boolean = true,
        val secureScreen: Boolean = false,
        val autoApplySession: Boolean = true,
        // New default-on behaviour features
        val autoStopVpn: Boolean = true,
        val showAdvanced: Boolean = false,
        val confirmSessionSwitch: Boolean = true,
        val warnBeforeShare: Boolean = true,
        /** App lock behind the device PIN/pattern/password (and fingerprint). */
        val appLock: Boolean = true,
        val lockTimeoutSeconds: Int = 30,
        val deviceSecure: Boolean = false,
        val locked: Boolean = false,
        /** Set when an encrypted export was opened and needs its password. */
        val pendingEncryptedImport: PendingEncryptedImport? = null,
        val activeSessionId: String? = null,
        // Animated confirmation of an automatic capture
        val capturePulse: Long = 0L,
        val captureLabel: String = "",
        // Detail pages: one per value and one per cookie
        val detailSessionId: String? = null,
        val detailKey: String? = null,
        val annotations: Map<String, Annotation> = emptyMap(),
        val integrityWarning: String = "",
    )

    private val prefs = AppPrefs(app)
    private val keyguard = app.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
    private val deviceSecureNow: Boolean get() = keyguard.isDeviceSecure
    private val repository = SessionRepository.get(app)
    private val vpn = CaptureVpnController(app)
    private val localCa by lazy {
        LocalCa(File(getApplication<Application>().filesDir, "ca"))
    }

    private val _state = MutableStateFlow(
        Ui(
            chromeSkin = prefs.chromeSkin,
            themeMode = prefs.themeMode,
            proxyPort = prefs.lastPort,
            bottomOmnibox = prefs.bottomOmnibox,
            dynamicColor = prefs.dynamicColor,
            secureScreen = prefs.secureScreen,
            autoApplySession = prefs.autoApplySession,
            autoStopVpn = prefs.autoStopVpn,
            showAdvanced = prefs.showAdvanced,
            confirmSessionSwitch = prefs.confirmSessionSwitch,
            warnBeforeShare = prefs.warnBeforeShare,
            appLock = prefs.appLock,
            lockTimeoutSeconds = prefs.lockTimeoutSeconds,
            deviceSecure = deviceSecureNow,
            // First launch of a fresh process starts locked when possible.
            locked = prefs.appLock && deviceSecureNow,
        )
    )

    private val backStack = ArrayDeque<Screen>()
    val state: StateFlow<Ui> = _state.asStateFlow()

    /** True once per VPN run; prevents repeated auto-stop on every mdk request. */
    private var autoStopArmed = true

    /** Elapsed-realtime stamp of the last real move to the background. */
    private var backgroundAt = 0L

    /** Debounces disk re-reads while a burst of captures arrives. */
    private var refreshJob: kotlinx.coroutines.Job? = null

    /** Guards against re-applying the same Chrome session and reloading forever. */
    private var lastAutoAppliedKey: String = ""

    val target = "https://student.metmans.edu.eg"
    val targetHost = "student.metmans.edu.eg"

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { repository.load() }
            _state.update { it.copy(sessions = loaded) }
        }
        viewModelScope.launch {
            CaptureState.sessions.collect { captured ->
                // Cheap, immediate UI feedback for every capture.
                _state.update { s ->
                    s.copy(
                        capturePulse = s.capturePulse + 1,
                        captureLabel = when {
                            captured.deviceKey.isNotBlank() -> "تم سحب mdk تلقائيًا"
                            captured.cookies.isNotEmpty() -> "تم سحب الجلسة والكوكيز تلقائيًا"
                            else -> "تم سحب بيانات الصفحة تلقائيًا"
                        },
                    )
                }

                // The service already persisted this capture. Re-reading and
                // decrypting the whole store on every request made bursts lag,
                // so refresh the list only after the burst goes quiet.
                refreshJob?.cancel()
                refreshJob = viewModelScope.launch {
                    kotlinx.coroutines.delay(350L)
                    val loaded = withContext(Dispatchers.IO) { repository.load() }
                    _state.update { it.copy(sessions = loaded) }
                }

                // Auto-apply only a newly observed Chrome/VPN binding, once per
                // mdk. Auto-applying a WebView capture back into the same WebView
                // reloaded the page on every request and caused the slowdown.
                if (_state.value.autoApplySession &&
                    captured.source == "chrome-vpn" &&
                    captured.deviceKey.isNotBlank()
                ) {
                    val key = captured.deviceKey + "|" + captured.cookies.size
                    if (key != lastAutoAppliedKey) {
                        lastAutoAppliedKey = key
                        _state.update { it.copy(pendingApply = captured, pendingApplyTrigger = "auto") }
                    }
                }

                // mdk is the stable binding we wait for. Once it is captured,
                // close the VPN so the user gets a clean, normal Chrome session.
                if (captured.deviceKey.isNotBlank() && _state.value.autoStopVpn && autoStopArmed) {
                    autoStopArmed = false
                    kotlinx.coroutines.delay(1_200L)
                    vpn.stop()
                    message("تم سحب mdk بنجاح — أُغلق VPN تلقائيًا. يمكنك الآن استخدام الجلسة بشكل طبيعي.")
                    LogBus.add("capture", "auto-stopped VPN after stable mdk capture")
                }
            }
        }
        viewModelScope.launch {
            ApplyDiagnostics.last.collect { report ->
                _state.update { it.copy(applyReport = report) }
            }
        }
        viewModelScope.launch {
            CaptureState.running.collect { value -> _state.update { it.copy(running = value) } }
        }
        viewModelScope.launch {
            CaptureState.vpnActive.collect { value -> _state.update { it.copy(vpnActive = value) } }
        }
        viewModelScope.launch {
            CaptureState.proxyPort.collect { value -> _state.update { it.copy(proxyPort = value) } }
        }
        viewModelScope.launch {
            CaptureState.message.collect { value ->
                if (value != null) {
                    _state.update { it.copy(message = value) }
                    CaptureState.message.value = null
                }
            }
        }
        refreshPermissions()
        loadCa()
        val warnings = buildList {
            if (!AppIntegrity.verifySignature(getApplication())) add("توقيع APK غير مطابق — لا تثبّت نسخًا معدّلة.")
            if (AppIntegrity.isDebuggerAttached()) add("تم اكتشاف مصحّح أخطاء متصل بالتطبيق.")
            if (AppIntegrity.looksRooted()) add("الجهاز يبدو جذّرًا (Root) — البيانات المحلية ليست محمية بالكامل.")
        }
        if (warnings.isNotEmpty()) {
            _state.update { it.copy(integrityWarning = warnings.joinToString("\n")) }
            LogBus.add("integrity", warnings.joinToString(" | "))
        }
    }

    fun refreshPermissions() {
        val context = getApplication<Application>()
        val camera = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        val notifications = if (android.os.Build.VERSION.SDK_INT >= 33) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        _state.update { it.copy(cameraGranted = camera, notificationsGranted = notifications) }
    }

    fun setCameraGranted(granted: Boolean) {
        _state.update { it.copy(cameraGranted = granted) }
        if (granted) message("تم منح إذن الكاميرا للتطبيق والمتصفح")
    }

    fun setNotificationGranted(granted: Boolean) {
        _state.update { it.copy(notificationsGranted = granted) }
    }

    fun loadCa() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val info = withContext(Dispatchers.IO) {
                runCatching {
                    val detail = localCa.info()
                    CaUi(detail.subject, detail.sha256, detail.notAfter, detail.pem, detail.der)
                }.onFailure {
                    LogBus.add("ca", "${it.javaClass.simpleName}: ${it.message}")
                }.getOrNull()
            }
            _state.update { it.copy(ca = info, busy = false) }
        }
    }

    fun toggleChromeSkin() {
        val value = !_state.value.chromeSkin
        prefs.chromeSkin = value
        _state.update { it.copy(chromeSkin = value) }
    }

    fun setThemeMode(mode: Int) {
        prefs.themeMode = mode
        _state.update { it.copy(themeMode = mode) }
    }

    fun toggleBottomOmnibox() {
        val value = !_state.value.bottomOmnibox
        prefs.bottomOmnibox = value
        _state.update { it.copy(bottomOmnibox = value) }
    }

    fun toggleDynamicColor() {
        val value = !_state.value.dynamicColor
        prefs.dynamicColor = value
        _state.update { it.copy(dynamicColor = value) }
    }

    fun toggleSecureScreen() {
        val value = !_state.value.secureScreen
        prefs.secureScreen = value
        _state.update { it.copy(secureScreen = value) }
    }

    fun toggleAutoApply() {
        val value = !_state.value.autoApplySession
        prefs.autoApplySession = value
        _state.update { it.copy(autoApplySession = value) }
    }

    fun toggleAutoStopVpn() {
        val value = !_state.value.autoStopVpn
        prefs.autoStopVpn = value
        _state.update { it.copy(autoStopVpn = value) }
    }

    fun toggleShowAdvanced() {
        val value = !_state.value.showAdvanced
        prefs.showAdvanced = value
        _state.update { it.copy(showAdvanced = value) }
    }

    fun toggleConfirmSessionSwitch() {
        val value = !_state.value.confirmSessionSwitch
        prefs.confirmSessionSwitch = value
        _state.update { it.copy(confirmSessionSwitch = value) }
    }

    fun toggleWarnBeforeShare() {
        val value = !_state.value.warnBeforeShare
        prefs.warnBeforeShare = value
        _state.update { it.copy(warnBeforeShare = value) }
    }

    // ---- App lock ---------------------------------------------------------

    /** Called by the activity in onStop; configuration changes must not lock. */
    fun onAppBackgrounded(changingConfigurations: Boolean) {
        if (!changingConfigurations) backgroundAt = SystemClock.elapsedRealtime()
    }

    /** Called by the activity in onStart: applies the idle timeout and refreshes the device state. */
    fun onAppForegrounded() {
        val secure = deviceSecureNow
        val elapsed = if (backgroundAt == 0L) {
            0L
        } else {
            (SystemClock.elapsedRealtime() - backgroundAt).coerceAtLeast(0L)
        }
        backgroundAt = 0L
        val lock = AppLockPolicy.shouldLock(
            enabled = prefs.appLock,
            deviceSecure = secure,
            alreadyLocked = _state.value.locked,
            backgroundForMillis = elapsed,
            timeoutSeconds = prefs.lockTimeoutSeconds,
        )
        _state.update {
            it.copy(
                deviceSecure = secure,
                appLock = prefs.appLock,
                lockTimeoutSeconds = prefs.lockTimeoutSeconds,
                locked = lock || (it.locked && secure && prefs.appLock),
            )
        }
    }

    /** Locks right now (Settings button). Refuses when the device has no secure lock. */
    fun lockNow() {
        if (!deviceSecureNow) {
            message("اضبط بصمة أو PIN/نمط للجهاز أولًا، ثم أعد المحاولة")
            _state.update { it.copy(deviceSecure = false) }
            return
        }
        prefs.appLock = true
        _state.update { it.copy(appLock = true, deviceSecure = true, locked = true) }
    }

    fun unlockApp() {
        _state.update { it.copy(locked = false) }
    }

    /** System screen that verifies the device PIN/pattern/password or fingerprint. */
    fun buildUnlockIntent(): Intent? = runCatching {
        keyguard.createConfirmDeviceCredentialIntent(
            "فتح Hacker Z24",
            "أدخل PIN/النمط أو استخدم البصمة",
        )
    }.getOrNull()

    /**
     * Enabling needs an actual device lock; without one the app cannot protect
     * itself, so the switch stays off and the user is told what to set up.
     */
    fun toggleAppLock() {
        val enabled = _state.value.appLock
        if (!enabled && !deviceSecureNow) {
            message("لا يوجد PIN/بصمة على الجهاز. اضبط قفل الشاشة من إعدادات Android ثم فعّل القفل")
            _state.update { it.copy(deviceSecure = false, appLock = false) }
            return
        }
        val value = !enabled
        prefs.appLock = value
        _state.update { it.copy(appLock = value, deviceSecure = deviceSecureNow) }
    }

    fun setLockTimeout(seconds: Int) {
        if (seconds !in AppLockPolicy.TIMEOUT_OPTIONS) return
        prefs.lockTimeoutSeconds = seconds
        _state.update { it.copy(lockTimeoutSeconds = seconds) }
    }

    // ---- System settings shortcuts (used by the ColorOS guide) ------------

    private fun openSystem(
        action: String,
        data: Uri? = null,
        configure: Intent.() -> Unit = {},
    ) {
        runCatching {
            val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (data != null) intent.data = data
            intent.configure()
            getApplication<Application>().startActivity(intent)
        }.onFailure { message("تعذر فتح إعدادات النظام: ${it.message}") }
    }

    fun openAppInfo() = openSystem(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${getApplication<Application>().packageName}"),
    )

    fun openBatterySettings() =
        openSystem(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)

    fun openVpnSettings() = openSystem(Settings.ACTION_VPN_SETTINGS)

    fun openNotificationSettings() = openSystem(
        Settings.ACTION_APP_NOTIFICATION_SETTINGS,
    ) {
        putExtra(Settings.EXTRA_APP_PACKAGE, getApplication<Application>().packageName)
    }

    /** Drawer destinations reset the stack; detail pages push onto it. */
    fun navigate(screen: Screen) {
        val current = _state.value.screen
        if (screen == current) return
        if (screen !in setOf(Screen.SessionDetail, Screen.ValueDetail, Screen.CookieDetail, Screen.RawSession)) {
            backStack.clear()
        } else {
            backStack.addLast(current)
        }
        _state.update { it.copy(screen = screen) }
    }

    fun back(): Boolean {
        val target = backStack.removeLastOrNull() ?: return false
        _state.update { it.copy(screen = target) }
        return true
    }

    fun openSessionDetail(id: String) {
        val session = _state.value.sessions.firstOrNull { it.id == id } ?: return
        navigate(Screen.SessionDetail)
        _state.update {
            it.copy(
                detailSessionId = id,
                detailKey = null,
                annotations = withContextSafe { repository.annotations(id) },
            )
        }
    }

    fun openValueDetail(key: String) {
        val id = _state.value.detailSessionId ?: return
        navigate(Screen.ValueDetail)
        _state.update {
            it.copy(
                detailKey = key,
                annotations = withContextSafe { repository.annotations(id) },
            )
        }
    }

    fun openCookieDetail(key: String) = openValueDetail("cookie:$key")

    /** Raw inspector: only meaningful from an open session detail. */
    fun openRawSession() {
        val id = _state.value.detailSessionId ?: return
        if (_state.value.sessions.none { it.id == id }) return
        navigate(Screen.RawSession)
    }

    /** Explicit raw copy, including secrets. The UI confirms before calling. */
    fun copyRawSession(session: CapturedSession) {
        copyText(
            SessionJson.rawText(session),
            "تم نسخ البيانات الخام مع الأسرار — لا تشاركها",
        )
    }

    /**
     * Raw export is the only path that can write device_id, and it never runs
     * automatically: the raw inspector calls it after an explicit confirmation.
     */
    fun exportRawSession(session: CapturedSession, share: Boolean) {
        viewModelScope.launch {
            val payload = withContext(Dispatchers.Default) { SessionJson.rawText(session) }
            val name = "HackerZ24-session-raw-${stamp()}.json"
            val bytes = payload.toByteArray(Charsets.UTF_8)
            if (share) {
                FileExporter.share(getApplication(), name, "application/json", bytes)
                message("تم فتح مشاركة نسخة خام بكل الأسرار")
            } else {
                val location = FileExporter.save(getApplication(), name, "application/json", bytes)
                message(
                    if (location != null) "تم حفظ النسخة الخام في $location"
                    else "تعذر الحفظ"
                )
            }
        }
    }

    fun saveAnnotation(key: String, note: String, enabled: Boolean) {
        val id = _state.value.detailSessionId ?: return
        viewModelScope.launch {
            val value = Annotation(note = note.trim(), enabled = enabled)
            withContext(Dispatchers.IO) { repository.setAnnotation(id, key, value) }
            _state.update {
                it.copy(
                    annotations = withContextSafe { repository.annotations(id) },
                    message = "تم حفظ بياناتك لهذا العنصر محليًا",
                )
            }
        }
    }

    private inline fun withContextSafe(block: () -> Map<String, Annotation>): Map<String, Annotation> =
        runCatching(block).getOrDefault(emptyMap())

    fun dismissCaptureBadge() {
        _state.update { it.copy(capturePulse = 0L, captureLabel = "") }
    }

    fun message(text: String) {
        _state.update { it.copy(message = text) }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

    fun setProxyPort(port: Int) {
        val safe = port.coerceIn(1024, 65535)
        prefs.lastPort = safe
        _state.update { it.copy(proxyPort = safe) }
    }

    /** Non-null when Android still needs the user to approve the VPN. */
    fun prepareVpnIntent(): Intent? = runCatching { vpn.prepare() }.getOrNull()

    /** Only call after consent, or when [prepareVpnIntent] returned null. */
    fun startVpnNow() {
        val port = _state.value.proxyPort
        prefs.lastPort = port
        autoStopArmed = true
        vpn.startVpn(port)
        message("جارٍ تشغيل VPN والوكيل المحلي على المنفذ $port…")
    }

    fun startProxyNow() {
        val port = _state.value.proxyPort
        prefs.lastPort = port
        autoStopArmed = true
        vpn.startProxyOnly(port)
        message("جارٍ تشغيل الوكيل المحلي فقط على المنفذ $port…")
    }

    fun onVpnDenied() {
        message("لم يتم منح إذن VPN — لن يبدأ الالتقاط. وافق على نافذة النظام ثم أعد المحاولة.")
    }

    fun stopCapture() {
        vpn.stop()
        message("جارٍ إيقاف الالتقاط…")
    }

    fun openChrome(url: String = target) {
        if (!_state.value.running) {
            message("شغّل VPN أو الوكيل أولًا من شاشة VPN، ثم افتح Chrome")
            return
        }
        vpn.openChrome(url)
    }

    fun openExternal(url: String) = vpn.openExternal(url)

    fun openWifiSettings() = vpn.openWifiSettings()

    fun openSecuritySettings() = vpn.openSecuritySettings()

    fun addSession(session: CapturedSession) {
        if (!isUseful(session)) return
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) { repository.upsert(session) }
            _state.update {
                it.copy(
                    sessions = updated,
                    message = "تم التقاط جلسة من ${session.site}"
                )
            }
        }
    }

    fun applySession(session: CapturedSession) {
        ApplyDiagnostics.clear()
        _state.update {
            it.copy(
                screen = Screen.Browser,
                pendingApply = session,
                pendingApplyTrigger = "manual",
                activeSessionId = session.id,
            )
        }
    }

    /**
     * Switch to a different account/session cleanly: wipe the internal
     * browser context first, then replay only the chosen session so no cookies
     * from the previous account survive.
     */
    fun switchSession(session: CapturedSession) {
        viewModelScope.launch {
            cleanBrowserContext()
            presentForApply(session, "switch", "تم تنظيف الجلسة السابقة وتطبيق الجلسة الجديدة")
        }
    }

    /** Cleanup + replay for the "why was it not applied?" diagnostic flow. */
    fun reapplySession(session: CapturedSession) {
        viewModelScope.launch {
            cleanBrowserContext()
            presentForApply(session, "manual", "تم تنظيف بيانات المتصفح وإعادة تطبيق الجلسة")
        }
    }

    private suspend fun cleanBrowserContext() {
        withContext(Dispatchers.IO) {
            runCatching {
                // removeAllCookies is async; wait briefly so the old account's
                // cookies are gone before the new session is replayed.
                val latch = java.util.concurrent.CountDownLatch(1)
                CookieManager.getInstance().removeAllCookies { latch.countDown() }
                latch.await(2, java.util.concurrent.TimeUnit.SECONDS)
                CookieManager.getInstance().flush()
                WebStorage.getInstance().deleteAllData()
                WebViewDatabase.getInstance(getApplication())
                    .clearHttpAuthUsernamePassword()
            }.onFailure { LogBus.add("session", "switch clean: ${it.message}") }
        }
    }

    private suspend fun presentForApply(session: CapturedSession, trigger: String, message: String) {
        ApplyDiagnostics.clear()
        withContext(Dispatchers.Main) {
            _state.update {
                it.copy(
                    screen = Screen.Browser,
                    pendingApply = session,
                    pendingApplyTrigger = trigger,
                    activeSessionId = session.id,
                    message = message,
                )
            }
        }
    }

    fun dismissApplyReport() {
        ApplyDiagnostics.clear()
        _state.update { it.copy(applyReport = null) }
    }

    fun consumePendingApply() {
        _state.update { it.copy(pendingApply = null) }
    }

    fun renameSession(id: String, label: String) {
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) { repository.rename(id, label) }
            _state.update {
                it.copy(
                    sessions = updated,
                    message = if (label.isBlank()) "تم مسح اسم الجلسة" else "تمت تسمية الجلسة: $label",
                )
            }
        }
    }

    fun deleteSession(id: String) {
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) { repository.delete(id) }
            _state.update { it.copy(sessions = updated, message = "تم حذف الجلسة") }
        }
    }

    fun clearSessions() {
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) { repository.clear() }
            _state.update { it.copy(sessions = updated, message = "تم مسح كل الجلسات") }
        }
    }

    fun importSessions(text: String, displayName: String = "") {
        if (text.isBlank()) {
            message("الملف فارغ")
            return
        }
        if (ExportCrypto.isEncrypted(text)) {
            _state.update {
                it.copy(pendingEncryptedImport = PendingEncryptedImport(text, displayName))
            }
            return
        }
        if (SessionJson.isMasked(text)) {
            message(
                "هذا ملف تصدير آمن بدون أسرار؛ لا يمكن استعادة الجلسة منه. " +
                    "استخدم تصديرًا كاملًا أو مشفّرًا."
            )
            return
        }
        importPlainText(text, displayName)
    }

    /** Called by the password dialog after the user types the export password. */
    fun confirmEncryptedImport(password: String) {
        val pending = _state.value.pendingEncryptedImport ?: return
        viewModelScope.launch {
            val plain = withContext(Dispatchers.Default) {
                ExportCrypto.decrypt(pending.text, password.toCharArray())
            }
            if (plain == null) {
                message("كلمة المرور غير صحيحة أو الملف تالف")
                return@launch
            }
            _state.update { it.copy(pendingEncryptedImport = null) }
            importPlainText(plain, pending.displayName)
        }
    }

    fun dismissEncryptedImport() {
        _state.update { it.copy(pendingEncryptedImport = null) }
    }

    private fun importPlainText(text: String, displayName: String) {
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.IO) { ImportParser.parse(text, displayName) }
            if (parsed.isEmpty()) {
                message("الملف لا يحتوي على قيم أو كوكيز صالحة")
                return@launch
            }
            val encoded = withContext(Dispatchers.IO) { SessionJson.encode(parsed) }
            val updated = withContext(Dispatchers.IO) { repository.import(encoded) }
            _state.update {
                it.copy(sessions = updated, message = "تم استيراد ${parsed.size} جلسة من ${displayName.ifBlank { "الملف" }}")
            }
        }
    }

    /** Called for files opened from another app or shared to Hacker Z24. */
    fun acceptIncomingText(text: String?, displayName: String) {
        if (text.isNullOrBlank()) {
            message("تعذر قراءة الملف المستقبل")
            return
        }
        importSessions(text, displayName)
    }

    fun saveCaToDownloads() {
        val ca = _state.value.ca ?: return message("لم تُنشأ الشهادة بعد")
        val location = FileExporter.save(
            getApplication(),
            "HackerZ24-CA.crt",
            "application/x-x509-ca-cert",
            ca.der
        )
        message(if (location != null) "تم حفظ الشهادة في $location" else "تعذر حفظ الشهادة — استخدم «مشاركة»")
    }

    fun shareCa() {
        val ca = _state.value.ca ?: return message("لم تُنشأ الشهادة بعد")
        CaManager.share(getApplication(), ca.der)
    }

    fun copyCaPem() {
        val ca = _state.value.ca ?: return message("لم تُنشأ الشهادة بعد")
        copyText(ca.pem, "تم نسخ الشهادة بصيغة PEM")
    }

    /**
     * Exports or shares saved sessions. SAFE is the default at every call site;
     * FULL requires the UI acknowledgement, ENCRYPTED requires a password.
     */
    fun exportSessions(
        session: CapturedSession?,
        all: Boolean,
        mode: ExportMode,
        password: String = "",
        share: Boolean = false,
    ) {
        val sessions = if (all) _state.value.sessions else listOfNotNull(session)
        if (sessions.isEmpty()) return message("لا توجد جلسات للتصدير")
        if (mode == ExportMode.ENCRYPTED && password.length < ExportCrypto.MIN_PASSWORD_LENGTH) {
            return message("كلمة المرور يجب أن تكون ${ExportCrypto.MIN_PASSWORD_LENGTH} أحرف على الأقل")
        }
        viewModelScope.launch {
            val built = withContext(Dispatchers.Default) {
                runCatching {
                    val plain = when (mode) {
                        ExportMode.SAFE -> SessionJson.encodeSafe(sessions)
                        ExportMode.FULL, ExportMode.ENCRYPTED ->
                            SessionJson.encodeForShare(sessions)
                    }
                    if (mode == ExportMode.ENCRYPTED) {
                        ExportCrypto.encrypt(plain, password.toCharArray())
                    } else {
                        plain
                    }
                }
            }
            if (built.isFailure) {
                message("تعذر تجهيز الملف: ${built.exceptionOrNull()?.message}")
                return@launch
            }
            val payload = built.getOrThrow()
            val suffix = when (mode) {
                ExportMode.SAFE -> "safe"
                ExportMode.FULL -> "full"
                ExportMode.ENCRYPTED -> "encrypted"
            }
            val scope = if (all) "sessions" else "session"
            val name = "HackerZ24-$scope-$suffix-${stamp()}.json"
            val bytes = payload.toByteArray(Charsets.UTF_8)
            if (share) {
                FileExporter.share(getApplication(), name, "application/json", bytes)
                message("تم فتح مشاركة ${modeLabel(mode)}")
            } else {
                val location = FileExporter.save(getApplication(), name, "application/json", bytes)
                message(
                    if (location != null) "تم حفظ ${modeLabel(mode)} في $location"
                    else "تعذر الحفظ"
                )
            }
        }
    }

    private fun modeLabel(mode: ExportMode): String = when (mode) {
        ExportMode.SAFE -> "نسخة آمنة بدون أسرار"
        ExportMode.FULL -> "نسخة كاملة مع الأسرار"
        ExportMode.ENCRYPTED -> "نسخة مشفّرة بكلمة مرور"
    }

    fun copySession(session: CapturedSession) {
        copyText(
            SessionJson.shareText(session, includeSecrets = false),
            "تم نسخ نسخة آمنة بدون أسرار"
        )
    }

    fun copyText(text: String, note: String) {
        runCatching {
            val manager = getApplication<Application>()
                .getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            manager.setPrimaryClip(ClipData.newPlainText("Hacker Z24", text))
            message(note)
        }.onFailure { message("تعذر النسخ: ${it.message}") }
    }

    fun clearWebViewData() {
        val context = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                WebStorage.getInstance().deleteAllData()
                WebViewDatabase.getInstance(context).clearHttpAuthUsernamePassword()
                context.cacheDir.deleteRecursively()
                context.externalCacheDir?.deleteRecursively()
            }.onFailure { LogBus.add("webview", "clear: ${it.message}") }
            withContext(Dispatchers.Main) {
                message("تم مسح كوكيز المتصفح والبيانات المؤقتة")
            }
        }
    }

    fun log(tag: String, text: String) = LogBus.add(tag, text)

    fun openUrlExternally(url: String) {
        runCatching {
            getApplication<Application>().startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure { message("تعذر فتح الرابط") }
    }

    fun isTargetHost(host: String): Boolean = CaptureParser.isTarget(host)

    private fun stamp(): String =
        SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())

    private fun isUseful(session: CapturedSession): Boolean {
        if (session.isCompleteBinding || session.hasLogin) return true
        val names = setOf(
            "mdk", "device_key", "met_device_key",
            "phpsessid", "ci_session", "laravel_session", "met_session", "token"
        )
        if (session.cookies.any { it.name.lowercase() in names }) return true
        return session.fields.keys.any { it.lowercase() in names }
    }
}
