package com.example.hackerz24.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Lock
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
import com.example.hackerz24.core.AppLockPolicy
import com.example.hackerz24.ui.HackerZ24ViewModel
import com.example.hackerz24.ui.components.HzScaffold
import com.example.hackerz24.ui.components.KeyValueRow
import com.example.hackerz24.ui.components.PageColumn
import com.example.hackerz24.ui.components.Pill
import com.example.hackerz24.ui.components.SectionCard

@OptIn(ExperimentalLayoutApi::class)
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
                    body = "مطفأ افتراضيًا لتتمكن من أخذ سكرين عادي. شغّله إذا أردت حماية شاشة القيم والكوكيز.",
                    checked = state.secureScreen,
                    onToggle = { vm.toggleSecureScreen() },
                )
                SwitchRow(
                    title = "تطبيق الجلسة تلقائيًا",
                    body = "بمجرد التقاط mdk يتم تطبيقه على المتصفح الداخلي (WebView) دون ضغط زر. لا يؤثر على Chrome الخارجي.",
                    checked = state.autoApplySession,
                    onToggle = { vm.toggleAutoApply() },
                )
                SwitchRow(
                    title = "إغلاق VPN بعد التقاط mdk",
                    body = "بعد سحب mdk بنجاح يُغلق VPN تلقائيًا ليعمل Chrome بشكل طبيعي دون تحذيرات الوكيل.",
                    checked = state.autoStopVpn,
                    onToggle = { vm.toggleAutoStopVpn() },
                )
                SwitchRow(
                    title = "تأكيد عند تبديل الجلسة",
                    body = "طلب تأكيد قبل مسح بيانات الجلسة الحالية وتطبيق جلسة أخرى.",
                    checked = state.confirmSessionSwitch,
                    onToggle = { vm.toggleConfirmSessionSwitch() },
                )
                SwitchRow(
                    title = "خيارات التصدير قبل المشاركة",
                    body = "عند التفعيل تظهر خيارات: نسخة آمنة بدون أسرار، نسخة كاملة بتحذير، أو مشفّرة بكلمة مرور. " +
                        "عند الإيقاف تُشارك نسخة آمنة مباشرة (بدون كلمة المرور أو قيم الكوكيز).",
                    checked = state.warnBeforeShare,
                    onToggle = { vm.toggleWarnBeforeShare() },
                )
                SwitchRow(
                    title = "الحقول المتقدمة",
                    body = "إظهار device_id وحقول التشخيص، وفتح «البيانات الخام» من تفاصيل الجلسة. " +
                        "mdk وحده يظهر في الوضع العادي لأن device_id يتغير دائمًا.",
                    checked = state.showAdvanced,
                    onToggle = { vm.toggleShowAdvanced() },
                )
                if (state.integrityWarning.isNotBlank()) {
                    androidx.compose.material3.Text(
                        state.integrityWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            SectionCard(title = "قفل التطبيق") {
                SwitchRow(
                    title = "قفل عند الفتح وبعد الخمول",
                    body = if (state.deviceSecure) {
                        "يطلب بصمة الجهاز أو PIN/النمط قبل عرض الجلسات والقيم والتصدير. " +
                            "تُستخدم شاشة قفل الجهاز نفسها، ولا يخزّن التطبيق أي PIN."
                    } else {
                        "غير متاح: لا يوجد PIN أو نمط أو بصمة على الجهاز. " +
                            "اضبط قفل الشاشة من إعدادات Android ثم فعّل القفل هنا."
                    },
                    checked = state.appLock && state.deviceSecure,
                    onToggle = { vm.toggleAppLock() },
                )
                if (state.appLock && state.deviceSecure) {
                    Text("مدة السماح بعد الخروج قبل القفل", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLockPolicy.TIMEOUT_OPTIONS.forEach { seconds ->
                            FilterChip(
                                selected = state.lockTimeoutSeconds == seconds,
                                onClick = { vm.setLockTimeout(seconds) },
                                label = { Text(AppLockPolicy.timeoutLabel(seconds)) },
                            )
                        }
                    }
                    Text(
                        "«فوري» يقفل التطبيق فور انتقاله للخلفية. التبديل بين الشاشات لا يقفل.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = { vm.lockNow() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Lock, null, Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("اقفل الآن")
                    }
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
                KeyValueRow("الإصدار", "1.2.4")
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
