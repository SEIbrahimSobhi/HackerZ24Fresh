package com.example.hackerz24.ui.browser

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.hackerz24.model.CapturedSession
import com.example.hackerz24.ui.HackerZ24ViewModel
import com.example.hackerz24.ui.Screen as AppScreen

/**
 * Chrome-like shell: omnibox, lock, progress line, tab count, overflow menu and
 * a bottom action strip. The actual content is the app's WebView.
 */
@Composable
fun BrowserScreen(
    vm: HackerZ24ViewModel,
    state: HackerZ24ViewModel.Ui,
    controller: BrowserController,
    onMenu: () -> Unit,
    onStartVpn: () -> Unit,
    onInstallCa: () -> Unit,
    onCameraPermission: () -> Unit
) {
    val context = LocalContext.current
    var addressDialog by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf(controller.url) }

    LaunchedEffect(state.pendingApply) {
        val pending = state.pendingApply ?: return@LaunchedEffect
        if (controller.webView != null) {
            controller.applySession(pending)
            vm.consumePendingApply()
            vm.message("تم تطبيق الجلسة على المتصفح")
        } else {
            controller.pendingSession = pending
            vm.consumePendingApply()
        }
    }

    Column(Modifier.fillMaxSize()) {
        ChromeTopBar(
            controller = controller,
            onMenu = onMenu,
            onAddressClick = {
                address = controller.url
                addressDialog = true
            },
            onOverflow = { menuOpen = true }
        )

        if (!state.running) {
            OnboardingStrip(
                hasCa = state.ca != null,
                onStartVpn = onStartVpn,
                onInstallCa = onInstallCa,
                onOpenVpn = { vm.navigate(AppScreen.Vpn) }
            )
        }

        Box(Modifier.weight(1f)) {
            ChromeWebView(
                controller = controller,
                chromeSkin = state.chromeSkin,
                onCapture = { vm.addSession(it) },
                onCameraPermissionRequest = onCameraPermission,
                modifier = Modifier.fillMaxSize()
            )
        }

        BrowserBottomBar(
            controller = controller,
            vpnActive = state.running,
            onHome = { controller.home() },
            onCapture = {
                vm.message("تم تشغيل الالتقاط اليدوي للصفحة")
                controller.webView?.let { view ->
                    com.example.hackerz24.capture.WebViewCapture.capture(
                        view,
                        BrowserController.HOST
                    ) { vm.addSession(it) }
                }
            },
            onVpn = { vm.navigate(AppScreen.Vpn) }
        )
    }

    DropdownMenu(
        expanded = menuOpen,
        onDismissRequest = { menuOpen = false }
    ) {
        DropdownMenuItem(
            text = { Text("تبويب جديد") },
            leadingIcon = { Icon(Icons.Outlined.Add, null) },
            onClick = {
                menuOpen = false
                controller.load(BrowserController.START_URL)
            }
        )
        DropdownMenuItem(
            text = { Text(if (controller.desktopMode) "وضع الهاتف" else "وضع سطح المكتب") },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            onClick = {
                menuOpen = false
                controller.setDesktop(!controller.desktopMode)
            }
        )
        DropdownMenuItem(
            text = { Text("التقاط الصفحة الآن") },
            leadingIcon = { Icon(Icons.Outlined.CameraAlt, null) },
            onClick = {
                menuOpen = false
                controller.webView?.let { view ->
                    com.example.hackerz24.capture.WebViewCapture.capture(
                        view,
                        BrowserController.HOST
                    ) { vm.addSession(it) }
                }
            }
        )
        DropdownMenuItem(
            text = { Text("نسخ رابط الصفحة") },
            leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
            onClick = {
                menuOpen = false
                vm.copyText(controller.url, "تم نسخ الرابط")
            }
        )
        DropdownMenuItem(
            text = { Text("مشاركة الصفحة") },
            leadingIcon = { Icon(Icons.Outlined.Share, null) },
            onClick = {
                menuOpen = false
                runCatching {
                    context.startActivity(
                        Intent.createChooser(
                            Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, controller.url)
                            },
                            "مشاركة"
                        )
                    )
                }
            }
        )
        DropdownMenuItem(
            text = { Text("فتح في Chrome") },
            leadingIcon = { Icon(Icons.Outlined.OpenInNew, null) },
            onClick = {
                menuOpen = false
                vm.openChrome(controller.url)
            }
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text("الجلسات") },
            leadingIcon = { Icon(Icons.Outlined.Shield, null) },
            onClick = {
                menuOpen = false
                vm.navigate(AppScreen.Sessions)
            }
        )
        DropdownMenuItem(
            text = { Text("الإعدادات") },
            leadingIcon = { Icon(Icons.Outlined.ChevronRight, null) },
            onClick = {
                menuOpen = false
                vm.navigate(AppScreen.Settings)
            }
        )
        DropdownMenuItem(
            text = { Text("مسح بيانات المتصفح") },
            leadingIcon = { Icon(Icons.Outlined.Clear, null) },
            onClick = {
                menuOpen = false
                vm.clearWebViewData()
            }
        )
    }

    if (addressDialog) {
        AlertDialog(
            onDismissRequest = { addressDialog = false },
            title = { Text("العنوان") },
            text = {
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    singleLine = true,
                    label = { Text("URL أو بحث") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = {
                        controller.load(address)
                        addressDialog = false
                    }),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    controller.load(address)
                    addressDialog = false
                }) { Text("انتقال") }
            },
            dismissButton = {
                TextButton(onClick = { addressDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun ChromeTopBar(
    controller: BrowserController,
    onMenu: () -> Unit,
    onAddressClick: () -> Unit,
    onOverflow: () -> Unit
) {
    val surface = MaterialTheme.colorScheme.surface
    Surface(color = surface, shadowElevation = 2.dp) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onMenu) {
                    Icon(
                        Icons.Outlined.Menu,
                        contentDescription = "القائمة",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clickable(onClick = onAddressClick)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 13.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val secure = controller.url.startsWith("https://")
                        Icon(
                            imageVector = if (secure) Icons.Outlined.Lock else Icons.Outlined.Warning,
                            contentDescription = null,
                            tint = if (secure) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = controller.url
                                .removePrefix("https://")
                                .removePrefix("http://")
                                .ifBlank { "ابحث أو أدخل عنوانًا" },
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (controller.loading) {
                            IconButton(
                                onClick = { controller.stop() },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Clear,
                                    contentDescription = "إيقاف",
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { controller.reload() },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Refresh,
                                    contentDescription = "تحديث",
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.width(4.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        "1",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
                IconButton(onClick = onOverflow) {
                    Icon(
                        Icons.Outlined.MoreVert,
                        contentDescription = "المزيد",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (controller.loading) {
                LinearProgressIndicator(
                    progress = { controller.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.Transparent
                )
            }
        }
    }
}

@Composable
private fun OnboardingStrip(
    hasCa: Boolean,
    onStartVpn: () -> Unit,
    onInstallCa: () -> Unit,
    onOpenVpn: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Outlined.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (!hasCa) "ثبّت الشهادة أولًا ثم شغّل VPN لالتقاط Chrome تلقائيًا"
                else "الالتقاط متوقف — شغّل VPN لبدء التقاط Chrome",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onOpenVpn) { Text("التفاصيل") }
            TextButton(onClick = if (!hasCa) onInstallCa else onStartVpn) {
                Text(if (!hasCa) "تثبيت" else "تشغيل")
            }
        }
    }
}

@Composable
private fun BrowserBottomBar(
    controller: BrowserController,
    vpnActive: Boolean,
    onHome: () -> Unit,
    onCapture: () -> Unit,
    onVpn: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { controller.goBack() }, enabled = controller.canGoBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "رجوع")
            }
            IconButton(onClick = { controller.goForward() }, enabled = controller.canGoForward) {
                Icon(Icons.Outlined.ArrowForward, contentDescription = "تقدم")
            }
            IconButton(onClick = onHome) {
                Icon(Icons.Outlined.Home, contentDescription = "الرئيسية")
            }
            IconButton(onClick = onCapture) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = "التقاط")
            }
            Box {
                IconButton(onClick = onVpn) {
                    Icon(
                        Icons.Outlined.Shield,
                        contentDescription = "VPN",
                        tint = if (vpnActive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (vpnActive) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 9.dp, end = 10.dp)
                            .size(7.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                    )
                }
            }
        }
    }
}

@Suppress("unused")
private fun CapturedSession.shortKey(): String =
    deviceKey.take(12).ifBlank { deviceId.take(12) }.ifBlank { id.take(8) }
