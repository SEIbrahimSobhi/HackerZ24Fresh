package com.example.hackerz24.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.hackerz24.ui.HackerZ24ViewModel
import com.example.hackerz24.ui.Screen
import com.example.hackerz24.ui.components.Callout
import com.example.hackerz24.ui.components.HzScaffold
import com.example.hackerz24.ui.components.KeyValueRow
import com.example.hackerz24.ui.components.PageColumn
import com.example.hackerz24.ui.components.Pill
import com.example.hackerz24.ui.components.SectionCard
import com.example.hackerz24.ui.components.StepHeader
import com.example.hackerz24.ui.theme.isAtLeastQ
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VpnScreen(
    vm: HackerZ24ViewModel,
    state: HackerZ24ViewModel.Ui,
    onMenu: () -> Unit,
    onStartVpn: () -> Unit,
    onStartProxy: () -> Unit,
    onInstallCa: () -> Unit,
    onSaveCa: () -> Unit
) {
    var portDialog by remember { mutableStateOf(false) }
    var portText by remember(state.proxyPort) { mutableStateOf(state.proxyPort.toString()) }

    HzScaffold(title = "VPN والالتقاط", onMenu = onMenu) { padding ->
        PageColumn(Modifier.padding(padding)) {
            val lastCapture = state.sessions.maxByOrNull { it.capturedAtMillis }
            SectionCard(title = "الحالة الآن") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(
                        if (state.running) "الوكيل يعمل" else "الوكيل متوقف",
                        if (state.running) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Pill(
                        if (state.vpnActive) "VPN نشط" else "VPN غير نشط",
                        if (state.vpnActive) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Pill(
                        "127.0.0.1:${state.proxyPort}",
                        MaterialTheme.colorScheme.tertiary
                    )
                }
                KeyValueRow("الجلسات المحفوظة", state.sessions.size.toString())
                KeyValueRow(
                    "آخر التقاط",
                    lastCapture?.let {
                        "${SimpleDateFormat("MM-dd HH:mm", Locale.US).format(Date(it.capturedAtMillis))} · ${it.sourceLabel()}"
                    } ?: "لا يوجد بعد"
                )
                KeyValueRow(
                    "إشعار الحالة",
                    if (state.notificationsGranted) "مفعّل" else "غير مسموح — قد لا يظهر على Android 13+"
                )
                if (state.running && !state.vpnActive && isAtLeastQ) {
                    Callout(
                        "الوكيل يعمل لكن VPN غير نشط: التقاط Chrome لن يعمل حتى تعيد تشغيل VPN. " +
                            "إن رفض النظام الإذن، وافق على نافذة VPN ثم أعد المحاولة.",
                        color = MaterialTheme.colorScheme.tertiary,
                        title = "VPN غير نشط"
                    )
                }
                if (state.running) {
                    Text(
                        "الإشعار الدائم يعرض الحالة وعدد الالتقاطات، وفيه زرّا «فتح Chrome» و«إيقاف» " +
                            "حتى لا تحتاج لفتح التطبيق أثناء الالتقاط.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            SectionCard(title = "ما الذي يحدث هنا؟") {
                Text(
                    "يشغّل التطبيق وكيل HTTPS محليًا على 127.0.0.1، ثم ينشئ VPN يعيد توجيه Chrome فقط " +
                        "إلى هذا الوكيل عبر إعداد HTTP Proxy الخاص بشبكة VPN. التطبيقات الأخرى لا تُلمس، " +
                        "ولا يخرج أي شيء من جهازك. الشهادة المحلية تُستخدم فقط لفك اتصال TLS مع الموقع المستهدف.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Callout(
                    "التقاط Chrome لا يعمل إلا بعد تثبيت الشهادة وتشغيل VPN. لا يفتح التطبيق Chrome تلقائيًا أبدًا.",
                    title = "مهم",
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            SectionCard(title = "الخطوات بالترتيب") {
                StepHeader(1, "ثبّت شهادة Hacker Z24", done = state.ca != null)
                Text(
                    "افتح «الشهادة» ثم اضغط تثبيت. اختر CA certificate ووافق على تحذير النظام.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { vm.navigate(Screen.Certificate) }) {
                        Text("فتح الشهادة")
                    }
                    OutlinedButton(onClick = onInstallCa) { Text("تثبيت الآن") }
                }

                Spacer(Modifier.height(4.dp))
                StepHeader(2, "شغّل VPN", done = state.vpnActive)
                Text(
                    if (!isAtLeastQ) {
                        "جهازك أقدم من Android 10. شغّل «الوكيل فقط» ثم اضبط Proxy الواي فاي يدويًا على 127.0.0.1:${state.proxyPort}."
                    } else {
                        "وافق على نافذة إذن VPN من النظام. لا تغلق التطبيق من قائمة التطبيقات الحديثة أثناء الالتقاط."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onStartVpn, enabled = !state.vpnActive) {
                        Icon(Icons.Outlined.PlayArrow, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تشغيل VPN")
                    }
                    OutlinedButton(onClick = onStartProxy, enabled = !state.running) {
                        Text("الوكيل فقط")
                    }
                    if (state.running) {
                        TextButton(onClick = { vm.stopCapture() }) {
                            Icon(Icons.Outlined.Stop, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إيقاف")
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                StepHeader(3, "افتح Chrome وسجّل الدخول", done = false)
                Text(
                    "بعد تشغيل VPN اضغط الزر أدناه. سجّل الدخول إلى بوابة الطالب بشكل طبيعي، " +
                        "وسيظهر الالتقاط هنا وفي شاشة الجلسات تلقائيًا.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.openChrome() }, enabled = state.running) {
                        Icon(Icons.Outlined.OpenInNew, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("فتح Chrome")
                    }
                    OutlinedButton(onClick = { vm.navigate(Screen.Sessions) }) {
                        Text("عرض الجلسات")
                    }
                }
            }

            SectionCard(title = "الشهادة والمنفذ") {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("منفذ الوكيل المحلي", fontWeight = FontWeight.SemiBold)
                        Text(
                            "${state.proxyPort} — غيّره فقط إذا كان مشغولًا",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { portDialog = true }) { Text("تغيير") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onSaveCa) { Text("حفظ الشهادة") }
                    OutlinedButton(onClick = { vm.openWifiSettings() }) {
                        Icon(Icons.Outlined.Wifi, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("إعدادات Wi-Fi")
                    }
                }
            }

            if (!state.notificationsGranted) {
                SectionCard(title = "إشعار الخدمة") {
                    Text(
                        "Android 13+ يحتاج إذن الإشعارات لإظهار حالة الالتقاط. يمكنك منحه من الإعدادات.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(onClick = { vm.navigate(Screen.Settings) }) {
                        Icon(Icons.Outlined.Settings, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("فتح الإعدادات")
                    }
                }
            }

            SectionCard(title = "إذا ظهر «الاتصال غير خاص» في Chrome") {
                Callout(
                    "هذا التحذير يعني أن Chrome لا يثق بشهادة Hacker Z24 بعد. " +
                        "الحل ليس الضغط على «متابعة إلى الموقع (غير آمن)»، بل تثبيت الشهادة بشكل صحيح " +
                        "ثم إغلاق Chrome تمامًا من التطبيقات الحديثة وفتحه مرة أخرى من زر «فتح Chrome» هنا.",
                    title = "لا تتجاهل التحذير",
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    "1) ثبّت الشهادة واختر «CA certificate». 2) أغلق Chrome من التطبيقات الحديثة (اسحبه للأعلى). " +
                        "3) شغّل VPN. 4) اضغط «فتح Chrome». 5) سجّل الدخول؛ ينبغي ألا يظهر التحذير.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onInstallCa) { Text("تثبيت الشهادة") }
                    OutlinedButton(onClick = { vm.openSecuritySettings() }) {
                        Icon(Icons.Outlined.Shield, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("إعدادات الأمان")
                    }
                    TextButton(onClick = { vm.navigate(Screen.Guide) }) { Text("الدليل") }
                }
            }

            SectionCard(title = "استكشاف الأخطاء") {
                Callout(
                    "إذا لم يظهر أي التقاط: تأكد أن الشهادة مثبتة كـ CA للمستخدم، وأن VPN يعمل، " +
                        "ثم أغلق Chrome تمامًا (كل التبويبات) وافتحه مرة أخرى. بعض إصدارات ColorOS " +
                        "توقف VPN بعد قفل الشاشة — استخدم إعدادات البطارية واسمح بالعمل في الخلفية.",
                    color = MaterialTheme.colorScheme.secondary
                )
                OutlinedButton(
                    onClick = { vm.navigate(Screen.Guide) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.CheckCircle, null, Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("الدليل الكامل خطوة بخطوة")
                }
            }
        }
    }

    if (portDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { portDialog = false },
            title = { Text("منفذ الوكيل") },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = portText,
                    onValueChange = { portText = it.filter(Char::isDigit).take(5) },
                    label = { Text("1024 – 65535") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.setProxyPort(portText.toIntOrNull() ?: 8888)
                    portDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { portDialog = false }) { Text("إلغاء") }
            }
        )
    }
}
