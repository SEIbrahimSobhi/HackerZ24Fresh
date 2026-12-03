package com.example.hackerz24.ui.browser

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.hackerz24.ui.HackerZ24ViewModel
import com.example.hackerz24.ui.Screen as AppScreen

/**
 * Two shells over the same WebView:
 *  - ordinary Hacker Z24 look (default, chromeSkin = false)
 *  - Chrome-prompt inspired look (opt-in), with a pill omnibox, tab grid,
 *    collapsible toolbar, new-tab page and quick-action sheet.
 * Both keep the status bar clear of content and respect navigation insets.
 */
@Composable
fun BrowserScreen(
    vm: HackerZ24ViewModel,
    state: HackerZ24ViewModel.Ui,
    controller: BrowserController,
    onMenu: () -> Unit,
    onStartVpn: () -> Unit,
    onInstallCa: () -> Unit,
    onCameraPermission: () -> Unit,
) {
    val context = LocalContext.current
    var addressDialog by remember { mutableStateOf(false) }
    var quickSheet by remember { mutableStateOf(false) }
    var tabGrid by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf(controller.url) }

    val captureNow: () -> Unit = {
        controller.webView?.let { view ->
            com.example.hackerz24.capture.WebViewCapture.capture(
                view, BrowserController.HOST
            ) { vm.addSession(it) }
        }
    }

    LaunchedEffect(state.pendingApply) {
        val pending = state.pendingApply ?: return@LaunchedEffect
        val trigger = state.pendingApplyTrigger
        if (controller.webView != null) {
            controller.applySession(pending, trigger)
            vm.consumePendingApply()
            if (trigger != "auto") vm.message("تم تطبيق الجلسة على المتصفح")
        } else {
            controller.pendingSession = pending
            controller.pendingSessionTrigger = trigger
            vm.consumePendingApply()
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (state.chromeSkin) {
            ChromeOmnibox(
                controller = controller,
                onMenu = onMenu,
                onAddress = {
                    address = controller.url
                    addressDialog = true
                },
                onTabs = {
                    controller.captureThumbnail()
                    tabGrid = true
                },
                onQuick = { quickSheet = true },
                captureNow = captureNow,
            )
        } else {
            PlainTopBar(
                controller = controller,
                onMenu = onMenu,
                onAddress = {
                    address = controller.url
                    addressDialog = true
                },
                onQuick = { quickSheet = true },
            )
        }

        if (!state.running) {
            OnboardingStrip(
                hasCa = state.ca != null,
                onStartVpn = onStartVpn,
                onInstallCa = onInstallCa,
                onOpenVpn = { vm.navigate(AppScreen.Vpn) },
            )
        }

        Box(Modifier.weight(1f)) {
            ChromeWebView(
                controller = controller,
                chromeSkin = state.chromeSkin,
                onCapture = { vm.addSession(it) },
                onCameraPermissionRequest = onCameraPermission,
                modifier = Modifier.fillMaxSize(),
            )

            // New Tab Page: the WebView stays mounted underneath so the login
            // and cookies are never lost when returning from the NTP.
            if (controller.isNewTab) {
                NewTabPage(
                    onSearch = { controller.load(it) },
                    onHome = { controller.home() },
                )
            }

            if (tabGrid) {
                TabGridSheet(
                    controller = controller,
                    onDismiss = { tabGrid = false },
                    onNewTab = {
                        controller.newTab()
                        tabGrid = false
                    },
                )
            }
        }

        if (state.chromeSkin && state.bottomOmnibox) {
            ChromeBottomOmnibox(
                controller = controller,
                onAddress = {
                    address = controller.url
                    addressDialog = true
                },
                onTabs = {
                    controller.captureThumbnail()
                    tabGrid = true
                },
                onHome = { controller.home() },
                onVpn = { vm.navigate(AppScreen.Vpn) },
                vpnActive = state.running,
            )
        } else {
            BrowserBottomBar(
                controller = controller,
                vpnActive = state.running,
                onHome = { controller.home() },
                onCapture = {
                    vm.message("تم تشغيل الالتقاط اليدوي للصفحة")
                    captureNow()
                },
                onVpn = { vm.navigate(AppScreen.Vpn) },
            )
        }
    }

    if (quickSheet) {
        QuickActionsSheet(
            onDismiss = { quickSheet = false },
            controller = controller,
            vm = vm,
            context = context,
            captureNow = captureNow,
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
                    modifier = Modifier.fillMaxWidth(),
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
            },
        )
    }
}

/** Ordinary Hacker Z24 toolbar — visually distinct from Chrome. */
@Composable
private fun PlainTopBar(
    controller: BrowserController,
    onMenu: () -> Unit,
    onAddress: () -> Unit,
    onQuick: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
        Column(Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onMenu) {
                    Icon(Icons.Outlined.Menu, contentDescription = "القائمة")
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f).height(46.dp).clickable(onClick = onAddress),
                ) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = controller.url.removePrefix("https://").removePrefix("http://")
                                .ifBlank { "ابحث أو أدخل عنوانًا" },
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (controller.loading) {
                            IconButton(onClick = { controller.stop() }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Outlined.Clear, contentDescription = "إيقاف", Modifier.size(16.dp))
                            }
                        } else {
                            IconButton(onClick = { controller.reload() }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "تحديث", Modifier.size(16.dp))
                            }
                        }
                    }
                }
                IconButton(onClick = onQuick) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "المزيد")
                }
            }
            LoadingLine(controller)
        }
    }
}

/** Chrome-style omnibox: lock, pill, mic, tab counter, menu; collapses on scroll. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChromeOmnibox(
    controller: BrowserController,
    onMenu: () -> Unit,
    onAddress: () -> Unit,
    onTabs: () -> Unit,
    onQuick: () -> Unit,
    captureNow: () -> Unit,
) {
    val compact = controller.scrollY > 120f
    val barHeight by animateDpAsState(targetValue = if (compact) 46.dp else 56.dp, label = "omnibox")
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
        Column(Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().height(barHeight).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onMenu) {
                    Icon(Icons.Outlined.Menu, contentDescription = "القائمة")
                }
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.weight(1f).height(42.dp).clickable(onClick = onAddress),
                ) {
                    Row(
                        Modifier.fillMaxSize().padding(start = 13.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val secure = controller.url.startsWith("https://")
                        Icon(
                            imageVector = if (secure) Icons.Outlined.Lock else Icons.Outlined.Warning,
                            contentDescription = null,
                            tint = if (secure) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = controller.url.removePrefix("https://").removePrefix("http://")
                                .ifBlank { "ابحث أو أدخل عنوانًا" },
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        AnimatedVisibility(visible = !compact) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = captureNow, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        Icons.Outlined.CameraAlt,
                                        contentDescription = "التقاط",
                                        Modifier.size(17.dp),
                                    )
                                }
                                IconButton(onClick = { controller.reload() }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        Icons.Outlined.Refresh,
                                        contentDescription = "تحديث",
                                        Modifier.size(17.dp),
                                    )
                                }
                                IconButton(onClick = onAddress, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Outlined.Mic, contentDescription = "بحث صوتي", Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.width(2.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.clickable(onClick = onTabs),
                ) {
                    Box(Modifier.size(34.dp, 34.dp), contentAlignment = Alignment.Center) {
                        Text("1", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
                IconButton(onClick = onQuick) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "المزيد")
                }
            }
            LoadingLine(controller)
        }
    }
}

@Composable
private fun LoadingLine(controller: BrowserController) {
    if (controller.loading) {
        LinearProgressIndicator(
            progress = { controller.progress },
            modifier = Modifier.fillMaxWidth().height(2.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = Color.Transparent,
        )
    }
}

@Composable
private fun OnboardingStrip(
    hasCa: Boolean,
    onStartVpn: () -> Unit,
    onInstallCa: () -> Unit,
    onOpenVpn: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Outlined.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (!hasCa) "ثبّت الشهادة أولًا ثم شغّل VPN لالتقاط Chrome تلقائيًا"
                else "الالتقاط متوقف — شغّل VPN لبدء التقاط Chrome",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onOpenVpn) { Text("التفاصيل") }
            TextButton(onClick = if (!hasCa) onInstallCa else onStartVpn) {
                Text(if (!hasCa) "تثبيت" else "تشغيل")
            }
        }
    }
}

@Composable
private fun NewTabPage(onSearch: (String) -> Unit, onHome: () -> Unit) {
    var query by remember { mutableStateOf("") }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                "Chrome",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("ابحث أو أدخل عنوانًا") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { if (query.isNotBlank()) onSearch(query) }),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
            )
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onHome) { Text("الصفحة الرئيسية: student.metmans.edu.eg") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TabGridSheet(
    controller: BrowserController,
    onDismiss: () -> Unit,
    onNewTab: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("التبويبات", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = onNewTab) { Icon(Icons.Outlined.Add, contentDescription = "تبويب جديد") }
            }
            Spacer(Modifier.height(8.dp))
            LazyVerticalGrid(columns = GridCells.Adaptive(140.dp)) {
                item {
                    Column(
                        Modifier
                            .padding(6.dp)
                            .clickable(onClick = onDismiss),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth().height(110.dp),
                        ) {
                            val bitmap = controller.thumbnail
                            if (bitmap != null) {
                                Image(bitmap.asImageBitmap(), contentDescription = null)
                            } else {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.GridView, contentDescription = null)
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (controller.isNewTab) "تبويب جديد" else "الصفحة الحالية",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickActionsSheet(
    onDismiss: () -> Unit,
    controller: BrowserController,
    vm: HackerZ24ViewModel,
    context: android.content.Context,
    captureNow: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
            QuickAction("تبويب جديد", Icons.Outlined.Add) { controller.newTab(); onDismiss() }
            QuickAction("الصفحة الرئيسية", Icons.Outlined.Home) { controller.home(); onDismiss() }
            QuickAction(
                if (controller.desktopMode) "وضع الهاتف" else "وضع سطح المكتب",
                Icons.Outlined.DarkMode,
            ) { controller.setDesktop(!controller.desktopMode); onDismiss() }
            QuickAction("التقاط الصفحة الآن", Icons.Outlined.CameraAlt) { captureNow(); onDismiss() }
            QuickAction("نسخ رابط الصفحة", Icons.Outlined.ContentCopy) {
                vm.copyText(controller.url, "تم نسخ الرابط"); onDismiss()
            }
            QuickAction("مشاركة الصفحة", Icons.Outlined.Share) {
                runCatching {
                    context.startActivity(
                        Intent.createChooser(
                            Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, controller.url)
                            },
                            "مشاركة",
                        )
                    )
                }
                onDismiss()
            }
            QuickAction("فتح في Chrome", Icons.Outlined.OpenInNew) { vm.openChrome(controller.url); onDismiss() }
            HorizontalDivider()
            QuickAction("الجلسات", Icons.Outlined.Shield) { vm.navigate(AppScreen.Sessions); onDismiss() }
            QuickAction("الإعدادات", Icons.Outlined.MoreVert) { vm.navigate(AppScreen.Settings); onDismiss() }
            QuickAction("مسح بيانات المتصفح", Icons.Outlined.Clear) { vm.clearWebViewData(); onDismiss() }
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun QuickAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ChromeBottomOmnibox(
    controller: BrowserController,
    onAddress: () -> Unit,
    onTabs: () -> Unit,
    onHome: () -> Unit,
    onVpn: () -> Unit,
    vpnActive: Boolean,
) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { controller.goBack() }, enabled = controller.canGoBack) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = "رجوع")
                }
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.weight(1f).height(42.dp).clickable(onClick = onAddress),
                ) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Lock, null, Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            controller.url.removePrefix("https://").removePrefix("http://"),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                IconButton(onClick = onTabs) {
                    Icon(Icons.Outlined.GridView, contentDescription = "التبويبات")
                }
            }
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = { controller.goBack() }, enabled = controller.canGoBack) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = "رجوع")
                }
                IconButton(onClick = { controller.goForward() }, enabled = controller.canGoForward) {
                    Icon(Icons.Outlined.ArrowForward, contentDescription = "تقدم")
                }
                IconButton(onClick = onHome) { Icon(Icons.Outlined.Home, contentDescription = "الرئيسية") }
                IconButton(onClick = onVpn) {
                    Icon(
                        Icons.Outlined.Shield,
                        contentDescription = "VPN",
                        tint = if (vpnActive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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
    onVpn: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { controller.goBack() }, enabled = controller.canGoBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "رجوع")
            }
            IconButton(onClick = { controller.goForward() }, enabled = controller.canGoForward) {
                Icon(Icons.Outlined.ArrowForward, contentDescription = "تقدم")
            }
            IconButton(onClick = onHome) { Icon(Icons.Outlined.Home, contentDescription = "الرئيسية") }
            IconButton(onClick = onCapture) { Icon(Icons.Outlined.CameraAlt, contentDescription = "التقاط") }
            Box {
                IconButton(onClick = onVpn) {
                    Icon(
                        Icons.Outlined.Shield,
                        contentDescription = "VPN",
                        tint = if (vpnActive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (vpnActive) {
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(top = 9.dp, end = 10.dp)
                            .size(7.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50)),
                    )
                }
            }
        }
    }
}
