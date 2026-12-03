package com.example.hackerz24.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.hackerz24.ui.HackerZ24ViewModel
import com.example.hackerz24.ui.components.HzScaffold
import com.example.hackerz24.ui.components.KeyValueRow
import com.example.hackerz24.ui.components.PageColumn
import com.example.hackerz24.ui.components.Pill
import com.example.hackerz24.ui.components.SectionCard

@Composable
fun SettingsScreen(
    vm: HackerZ24ViewModel,
    state: HackerZ24ViewModel.Ui,
    onMenu: () -> Unit,
    onRequestCamera: () -> Unit,
    onRequestNotifications: () -> Unit,
    onInstallCa: () -> Unit
) {
    var confirmClear by remember { mutableStateOf(false) }

    HzScaffold(title = "الإعدادات", onMenu = onMenu) { padding ->
        PageColumn(Modifier.padding(padding)) {
            SectionCard(title = "المظهر") {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("واجهة Chrome", fontWeight = FontWeight.SemiBold)
                        Text(
                            "ألوان وأدوات مثل Chrome + User-Agent مطابق. هذا ليس متصفح Chrome الحقيقي.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = state.chromeSkin, onCheckedChange = { vm.toggleChromeSkin() })
                }
                Text("الوضع", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.themeMode == -1,
                        onClick = { vm.setThemeMode(-1) },
                        label = { Text("النظام") }
                    )
                    FilterChip(
                        selected = state.themeMode == 0,
                        onClick = { vm.setThemeMode(0) },
                        label = { Text("فاتح") }
                    )
                    FilterChip(
                        selected = state.themeMode == 1,
                        onClick = { vm.setThemeMode(1) },
                        label = { Text("داكن") }
                    )
                }
                if (state.chromeSkin) {
                    SwitchRow(
                        title = "شريط العنوان في الأسفل",
                        body = "يقوم شريط Chrome إلى الأسفل لسهولة الوصول على الهواتف الطويلة.",
                        checked = state.bottomOmnibox,
                        onToggle = { vm.toggleBottomOmnibox() },
                    )
                    SwitchRow(
                        title = "ألوان Material You",
                        body = "يستخدم ألوان النظام على Android 12 فأعلى بدل رمادي Chrome الثابت.",
                        checked = state.dynamicColor,
                        onToggle = { vm.toggleDynamicColor() },
                    )
                }
            }

            SectionCard(title = "الخصوصية والأمان") {
                SwitchRow(
                    title = "منع لقطات الشاشة",
                    body = "يمنع لقطات الشاشة وظهور المحتوى في النافذة الأخيرة عند عرض القيم والكوكيز.",
                    checked = state.secureScreen,
                    onToggle = { vm.toggleSecureScreen() },
                )
                SwitchRow(
                    title = "تطبيق الجلسة تلقائيًا",
                    body = "بمجرد التقاط جلسة جديدة يتم تطبيقها على المتصفح الداخلي دون ضغط زر.",
                    checked = state.autoApplySession,
                    onToggle = { vm.toggleAutoApply() },
                )
                if (state.integrityWarning.isNotBlank()) {
                    androidx.compose.material3.Text(
                        state.integrityWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            SectionCard(title = "الأذونات") {
                PermissionRow(
                    title = "الكاميرا",
                    body = "للتطبيق وصفحات الويب التي تطلب كاميرا.",
                    granted = state.cameraGranted,
                    onRequest = onRequestCamera
                )
                if (Build.VERSION.SDK_INT >= 33) {
                    PermissionRow(
                        title = "الإشعارات",
                        body = "لإظهار حالة الالتقاط في شريط الإشعارات.",
                        granted = state.notificationsGranted,
                        onRequest = onRequestNotifications
                    )
                }
                OutlinedButton(onClick = onInstallCa) {
                    Icon(Icons.Outlined.Security, null, Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تثبيت شهادة CA")
                }
            }

            SectionCard(title = "الوكيل والالتقاط") {
                KeyValueRow("المنفذ الحالي", state.proxyPort.toString(), mono = true)
                KeyValueRow("حالة الوكيل", if (state.running) "يعمل" else "متوقف")
                KeyValueRow("حالة VPN", if (state.vpnActive) "نشط" else "غير نشط")
                Text(
                    "لتغيير المنفذ استخدم شاشة VPN. بعد التغيير أعد تشغيل الالتقاط.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SectionCard(title = "البيانات") {
                Text(
                    "مسح بيانات المتصفح يحذف الكوكيز وlocalStorage وذاكرة التخزين المؤقت. " +
                        "الجلسات المحفوظة تبقى في شاشة الجلسات حتى تحذفها.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { confirmClear = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Clear, null, Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("مسح بيانات المتصفح")
                }
            }

            SectionCard(title = "معلومات") {
                KeyValueRow("الإصدار", "1.0.0")
                KeyValueRow("الهدف", "student.metmans.edu.eg", mono = true)
                KeyValueRow("التخزين", "AES-GCM + Android Keystore", mono = true)
                Text(
                    "لا توجد قراءة للحافظة، ولا لصق ذكي، ولا إرسال بيانات لخادم خارجي.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("مسح بيانات المتصفح؟") },
            text = { Text("سيتم تسجيل الخروج من المواقع داخل المتصفح الداخلي.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.clearWebViewData()
                    confirmClear = false
                }) { Text("مسح") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    body: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}

@Composable
private fun PermissionRow(
    title: String,
    body: String,
    granted: Boolean,
    onRequest: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                Pill(
                    if (granted) "ممنوح" else "مرفوض",
                    if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!granted) {
            TextButton(onClick = onRequest) { Text("منح") }
        }
    }
}
