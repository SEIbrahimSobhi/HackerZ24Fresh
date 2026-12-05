package com.example.hackerz24.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.hackerz24.model.Annotation
import com.example.hackerz24.ui.browser.BrowserController
import com.example.hackerz24.ui.browser.BrowserScreen
import com.example.hackerz24.ui.components.ApplyReportDialog
import com.example.hackerz24.ui.components.CaptureBadge
import com.example.hackerz24.ui.components.DrawerContent
import com.example.hackerz24.ui.components.EmptyState
import com.example.hackerz24.ui.components.EncryptedImportDialog
import com.example.hackerz24.ui.components.HzScaffold
import com.example.hackerz24.ui.components.LockScreen
import com.example.hackerz24.ui.screens.AboutScreen
import com.example.hackerz24.ui.screens.CertificateScreen
import com.example.hackerz24.ui.screens.LogsScreen
import com.example.hackerz24.ui.screens.RawSessionScreen
import com.example.hackerz24.ui.screens.SessionDetailScreen
import com.example.hackerz24.ui.screens.SessionsScreen
import com.example.hackerz24.ui.screens.SettingsScreen
import com.example.hackerz24.ui.screens.VpnScreen
import com.example.hackerz24.ui.screens.WelcomeScreen
import com.example.hackerz24.ui.theme.HackerZ24Theme
import com.example.hackerz24.ui.theme.findActivity
import com.example.hackerz24.vpn.CaManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val vm: HackerZ24ViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Keep the content below the status bar / camera cut-out on every device.
        // Android 15's forced edge-to-edge is opted out in values-v35/themes.xml.
        WindowCompat.setDecorFitsSystemWindows(window, true)
        handleIncoming(intent)
        setContent {
            AppRoot(vm)
        }
    }

    override fun onStart() {
        super.onStart()
        vm.onAppForegrounded()
    }

    override fun onStop() {
        vm.onAppBackgrounded(isChangingConfigurations)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncoming(intent)
    }

    /** Reads a file opened via ACTION_VIEW or shared via ACTION_SEND. */
    @Suppress("DEPRECATION")
    private fun handleIncoming(intent: Intent?) {
        val uri: Uri = when (intent?.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> intent.getParcelableExtra(Intent.EXTRA_STREAM)
            else -> null
        } ?: return
        lifecycleScope.launch(Dispatchers.IO) {
            val name = runCatching {
                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (column >= 0 && cursor.moveToFirst()) cursor.getString(column) else null
                }
            }.getOrNull() ?: uri.lastPathSegment ?: "ملف مستقبل"
            val text = runCatching {
                contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()
            withContext(Dispatchers.Main) { vm.acceptIncomingText(text, name) }
        }
    }
}

@Composable
fun AppRoot(vm: HackerZ24ViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context.findActivity()
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHost = remember { SnackbarHostState() }
    val browser = remember { BrowserController() }
    var lastBackAt by remember { mutableLongStateOf(0L) }
    var unlockError by remember { mutableStateOf<String?>(null) }

    val unlockLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            unlockError = null
            vm.unlockApp()
        } else {
            unlockError = "لم يتم التحقق — التطبيق ما زال مقفلًا."
        }
    }

    val unlock: () -> Unit = {
        val intent = vm.buildUnlockIntent()
        if (intent == null) {
            unlockError = "لا يوجد PIN أو بصمة على الجهاز. اضبط قفل الشاشة من إعدادات Android."
        } else {
            runCatching { unlockLauncher.launch(intent) }
                .onFailure { unlockError = "تعذر فتح شاشة التحقق: ${it.message}" }
        }
    }

    DisposableEffect(Unit) {
        onDispose { browser.destroy() }
    }

    // Block screenshots on screens that show captured values (opt-in setting).
    DisposableEffect(state.secureScreen) {
        val window = activity?.window
        if (state.secureScreen) window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        vm.setCameraGranted(granted)
        if (granted) {
            browser.grantPendingCamera()
        } else {
            browser.denyPendingCamera()
            vm.message("رفضت إذن الكاميرا — يمكنك منحه من الإعدادات")
        }
    }

    val notificationsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> vm.setNotificationGranted(granted) }

    val vpnConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) vm.startVpnNow() else vm.onVpnDenied()
    }

    val installCaLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        vm.message(
            if (result.resultCode == Activity.RESULT_OK) {
                "تم فتح شاشة تثبيت الشهادة. أكمل من إعدادات Android."
            } else {
                "أُلغيت شاشة التثبيت. جرّب من إعدادات الأمان إن لم تظهر."
            }
        )
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        if (text.isNullOrBlank()) {
            vm.message("تعذر قراءة الملف")
        } else {
            val name = runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (column >= 0 && cursor.moveToFirst()) cursor.getString(column) else null
                }
            }.getOrNull() ?: uri.lastPathSegment.orEmpty()
            vm.importSessions(text, name)
        }
    }

    val requestCamera: () -> Unit = {
        cameraLauncher.launch(Manifest.permission.CAMERA)
    }

    val requestNotifications: () -> Unit = {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.setNotificationGranted(true)
        }
    }

    val installCa: () -> Unit = {
        val ca = state.ca
        if (ca == null) {
            vm.message("الشهادة قيد الإنشاء، انتظر لحظة ثم أعد المحاولة")
            vm.loadCa()
        } else {
            runCatching { installCaLauncher.launch(CaManager.installIntent(context, ca.der)) }
                .onFailure { vm.message("تعذر فتح شاشة التثبيت: ${it.message}") }
        }
    }

    val startVpn: () -> Unit = {
        val consent = vm.prepareVpnIntent()
        if (consent == null) {
            vm.startVpnNow()
        } else {
            runCatching { vpnConsentLauncher.launch(consent) }
                .onFailure { vm.message("تعذر فتح نافذة إذن VPN: ${it.message}") }
        }
    }

    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }
    val closeDrawer: () -> Unit = { scope.launch { drawerState.close() } }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHost.showSnackbar(message)
        vm.clearMessage()
    }

    // Back never leaves the app on the first press: drawer -> detail -> web page
    // -> previous screen -> double press to exit.
    BackHandler(enabled = drawerState.isOpen) { closeDrawer() }
    BackHandler(enabled = drawerState.isClosed) {
        when {
            state.screen in setOf(
                Screen.SessionDetail, Screen.ValueDetail, Screen.CookieDetail, Screen.RawSession
            ) -> {
                if (!vm.back()) vm.navigate(Screen.Sessions)
            }

            state.screen == Screen.Browser && browser.canGoBack -> browser.goBack()

            state.screen != Screen.Browser -> vm.navigate(Screen.Browser)

            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackAt < 2_000L) {
                    activity?.finish()
                } else {
                    lastBackAt = now
                    scope.launch { snackbarHost.showSnackbar("اضغط رجوع مرة أخرى للخروج") }
                }
            }
        }
    }

    HackerZ24Theme(chromeSkin = state.chromeSkin) {
        // First install only: a warm welcome that also asks for the camera and
        // notification permissions before the user reaches the browser.
        if (!state.onboardingSeen && !state.locked) {
            WelcomeScreen(
                cameraGranted = state.cameraGranted,
                notificationsGranted = state.notificationsGranted,
                onRequestCamera = requestCamera,
                onRequestNotifications = requestNotifications,
                onContinue = { vm.completeOnboarding() },
            )
            return@HackerZ24Theme
        }

        Box(Modifier.fillMaxSize()) {
            // While locked, the whole tree is disposed so no Dialog window can
            // float above the lock layer. The WebView is owned by the
            // controller and is reattached after unlocking.
            if (!state.locked) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                // The drawer opens from its toolbar icon only; edge swipes are
                // disabled so horizontal browsing never opens it by accident.
                gesturesEnabled = false,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DrawerContent(
                            current = state.screen,
                            running = state.running,
                            vpnActive = state.vpnActive,
                            sessionCount = state.sessions.size,
                            onSelect = { screen ->
                                vm.navigate(screen)
                                closeDrawer()
                            }
                        )
                    }
                }
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHost) },
                    // Each screen's own Scaffold handles system-bar padding.
                    contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0.dp),
                ) { _ ->
                    when (state.screen) {
                        Screen.Browser -> BrowserScreen(
                            vm = vm,
                            state = state,
                            controller = browser,
                            onMenu = openDrawer,
                            onStartVpn = startVpn,
                            onInstallCa = installCa,
                            onCameraPermission = requestCamera,
                        )

                        Screen.Sessions -> SessionsScreen(
                            vm = vm,
                            state = state,
                            onMenu = openDrawer,
                            onImportFile = {
                                importLauncher.launch(
                                    arrayOf("application/json", "text/plain", "*/*")
                                )
                            },
                            onOpenDetail = { vm.openSessionDetail(it) },
                        )

                        Screen.SessionDetail -> {
                            val session = state.sessions.firstOrNull { it.id == state.detailSessionId }
                            HzScaffold(title = Screen.SessionDetail.title, onMenu = openDrawer) { padding ->
                                Box(Modifier.padding(padding)) {
                                    if (session != null) {
                                        SessionDetailScreen.SessionOverview(
                                            session = session,
                                            annotations = state.annotations,
                                            showAdvanced = state.showAdvanced,
                                            report = state.applyReport,
                                            onReapply = { vm.reapplySession(session) },
                                            onValue = { vm.openValueDetail(it) },
                                            onCookie = { vm.openCookieDetail(it) },
                                            onRaw = { vm.openRawSession() },
                                            onEnableAdvanced = { vm.toggleShowAdvanced() },
                                        )
                                    } else {
                                        EmptyState("الجلسة غير موجودة", "ربما تم حذفها. ارجع إلى قائمة الجلسات.")
                                    }
                                }
                            }
                        }

                        Screen.ValueDetail, Screen.CookieDetail -> {
                            val session = state.sessions.firstOrNull { it.id == state.detailSessionId }
                            val key = state.detailKey.orEmpty()
                            HzScaffold(
                                title = if (state.screen == Screen.CookieDetail) {
                                    Screen.CookieDetail.title
                                } else {
                                    Screen.ValueDetail.title
                                },
                                onMenu = openDrawer,
                            ) { padding ->
                                Box(Modifier.padding(padding)) {
                                    if (session != null) {
                                        SessionDetailScreen.ValueDetail(
                                            session = session,
                                            key = key,
                                            annotation = state.annotations[key] ?: Annotation(),
                                            onSave = { note, enabled ->
                                                vm.saveAnnotation(key, note, enabled)
                                            },
                                        )
                                    } else {
                                        EmptyState("العنصر غير موجود", "ارجع إلى تفاصيل الجلسة.")
                                    }
                                }
                            }
                        }

                        Screen.RawSession -> {
                            val session = state.sessions.firstOrNull { it.id == state.detailSessionId }
                            HzScaffold(title = Screen.RawSession.title, onMenu = openDrawer) { padding ->
                                Box(Modifier.padding(padding)) {
                                    if (session != null) {
                                        RawSessionScreen(
                                            session = session,
                                            onCopySafe = { vm.copySession(session) },
                                            onCopyRaw = { vm.copyRawSession(session) },
                                            onExportRaw = { share ->
                                                vm.exportRawSession(session, share)
                                            },
                                        )
                                    } else {
                                        EmptyState("الجلسة غير موجودة", "ربما تم حذفها. ارجع إلى قائمة الجلسات.")
                                    }
                                }
                            }
                        }

                        Screen.Vpn -> VpnScreen(
                            vm = vm,
                            state = state,
                            onMenu = openDrawer,
                            onStartVpn = startVpn,
                            onStartProxy = { vm.startProxyNow() },
                            onInstallCa = installCa,
                            onSaveCa = { vm.saveCaToDownloads() },
                        )

                        Screen.Certificate -> CertificateScreen(
                            vm = vm,
                            state = state,
                            onMenu = openDrawer,
                            onInstallCa = installCa,
                        )

                        Screen.Settings -> SettingsScreen(
                            vm = vm,
                            state = state,
                            onMenu = openDrawer,
                            onRequestCamera = requestCamera,
                            onRequestNotifications = requestNotifications,
                            onInstallCa = installCa,
                        )

                        Screen.Logs -> LogsScreen(vm = vm, onMenu = openDrawer)

                        Screen.About -> AboutScreen(onMenu = openDrawer)
                    }
                }
            }

            // Animated confirmation that a session was pulled automatically.
            if (!state.locked) {
                CaptureBadge(
                    pulse = state.capturePulse,
                    label = state.captureLabel,
                    onDismiss = { vm.dismissCaptureBadge() },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 8.dp),
                )
            }

            // Explain why a replay worked (or not). Automatic successful applies
            // stay silent so the Chrome flow is not interrupted; failures and
            // manual applies always show the report.
            val report = state.applyReport
            if (!state.locked && report != null && !(report.isAuto && report.isFullyApplied)) {
                ApplyReportDialog(
                    report = report,
                    session = state.sessions.firstOrNull { it.id == report.sessionId },
                    onReapply = { target -> vm.reapplySession(target) },
                    onOpenPortal = {
                        vm.dismissApplyReport()
                        vm.navigate(Screen.Browser)
                    },
                    onDismiss = { vm.dismissApplyReport() },
                )
            }

            // Encrypted exports need their password before ImportParser can run.
            if (!state.locked) {
                state.pendingEncryptedImport?.let { pending ->
                    EncryptedImportDialog(
                        displayName = pending.displayName,
                        onConfirm = { password -> vm.confirmEncryptedImport(password) },
                        onDismiss = { vm.dismissEncryptedImport() },
                    )
                }
            }
            }

            LaunchedEffect(state.locked) {
                if (!state.locked) unlockError = null
            }

            // Opaque lock layer above everything, including snackbars.
            if (state.locked) {
                // Back must never dismiss the lock; only the system check does.
                BackHandler { }
                LockScreen(error = unlockError, onUnlock = unlock)
            }
        }
    }
}
