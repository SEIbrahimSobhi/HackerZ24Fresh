package com.example.hackerz24.ui

import android.Manifest
import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.hackerz24.ui.browser.BrowserController
import com.example.hackerz24.ui.browser.BrowserScreen
import com.example.hackerz24.ui.components.DrawerContent
import com.example.hackerz24.ui.screens.AboutScreen
import com.example.hackerz24.ui.screens.CertificateScreen
import com.example.hackerz24.ui.screens.GuideScreen
import com.example.hackerz24.ui.screens.LogsScreen
import com.example.hackerz24.ui.screens.SessionsScreen
import com.example.hackerz24.ui.screens.SettingsScreen
import com.example.hackerz24.ui.screens.VpnScreen
import com.example.hackerz24.ui.theme.HackerZ24Theme
import com.example.hackerz24.vpn.CaManager
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: HackerZ24ViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppRoot(vm)
        }
    }
}

@Composable
fun AppRoot(vm: HackerZ24ViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHost = remember { SnackbarHostState() }
    val browser = remember { BrowserController() }

    DisposableEffect(Unit) {
        onDispose { browser.destroy() }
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
        if (text.isNullOrBlank()) vm.message("تعذر قراءة الملف") else vm.importSessions(text)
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

    BackHandler(enabled = drawerState.isOpen) { closeDrawer() }
    BackHandler(
        enabled = drawerState.isClosed && state.screen == Screen.Browser && browser.canGoBack
    ) { browser.goBack() }

    HackerZ24Theme(chromeSkin = state.chromeSkin, themeMode = state.themeMode) {
        ModalNavigationDrawer(
            drawerState = drawerState,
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
                snackbarHost = { SnackbarHost(snackbarHost) }
            ) { padding ->
                when (state.screen) {
                    Screen.Browser -> BrowserScreen(
                        vm = vm,
                        state = state,
                        controller = browser,
                        onMenu = openDrawer,
                        onStartVpn = startVpn,
                        onInstallCa = installCa,
                        onCameraPermission = requestCamera
                    )

                    Screen.Sessions -> SessionsScreen(
                        vm = vm,
                        state = state,
                        onMenu = openDrawer,
                        onImportFile = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                    )

                    Screen.Vpn -> VpnScreen(
                        vm = vm,
                        state = state,
                        onMenu = openDrawer,
                        onStartVpn = startVpn,
                        onStartProxy = { vm.startProxyNow() },
                        onInstallCa = installCa,
                        onSaveCa = { vm.saveCaToDownloads() }
                    )

                    Screen.Certificate -> CertificateScreen(
                        vm = vm,
                        state = state,
                        onMenu = openDrawer,
                        onInstallCa = installCa
                    )

                    Screen.Guide -> GuideScreen(vm = vm, onMenu = openDrawer)

                    Screen.Settings -> SettingsScreen(
                        vm = vm,
                        state = state,
                        onMenu = openDrawer,
                        onRequestCamera = requestCamera,
                        onRequestNotifications = requestNotifications,
                        onInstallCa = installCa
                    )

                    Screen.Logs -> LogsScreen(vm = vm, onMenu = openDrawer)

                    Screen.About -> AboutScreen(vm = vm, onMenu = openDrawer)
                }
            }
        }
    }
}
