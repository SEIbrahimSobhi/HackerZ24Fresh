package com.example.hackerz24.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.hackerz24.ui.HackerZ24ViewModel
import com.example.hackerz24.ui.components.Callout
import com.example.hackerz24.ui.components.HzScaffold
import com.example.hackerz24.ui.components.KeyValueRow
import com.example.hackerz24.ui.components.MonoBlock
import com.example.hackerz24.ui.components.PageColumn
import com.example.hackerz24.ui.components.SectionCard

@Composable
fun CertificateScreen(
    vm: HackerZ24ViewModel,
    state: HackerZ24ViewModel.Ui,
    onMenu: () -> Unit,
    onInstallCa: () -> Unit
) {
    val ca = state.ca
    HzScaffold(title = "شهادة Hacker Z24", onMenu = onMenu) { padding ->
        PageColumn(Modifier.padding(padding)) {
            if (ca == null) {
                SectionCard(title = if (state.busy) "جارٍ تحضير الشهادة" else "تعذر تحميل الشهادة") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.busy) {
                            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                Icons.Outlined.Refresh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            if (state.busy) "يتم إنشاء مفتاح CA محلي وحفظه مشفّرًا داخل التطبيق…"
                            else "لم يتمكن التطبيق من إنشاء الشهادة. راجع السجل ثم أعد المحاولة."
                        )
                    }
                    if (!state.busy) {
                        TextButton(onClick = { vm.loadCa() }) {
                            Icon(Icons.Outlined.Refresh, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إعادة المحاولة")
                        }
                    }
                }
                if (!state.busy) {
                    Callout(
                        "إن استمرت المشكلة افتح «السجل» وأرسل آخر الأسطر. لا تُنشئ الشهادة من جديد قبل قراءة السبب.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                SectionCard(title = "بيانات الشهادة") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                "Hacker Z24 Local CA",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "صالحة حتى ${ca.notAfter}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    KeyValueRow("Subject", ca.subject, mono = true)
                    KeyValueRow("SHA-256", ca.sha256, mono = true, maxLines = 4)
                    KeyValueRow("الحجم", "${ca.der.size} bytes · DER / X.509", mono = true)
                }

                SectionCard(title = "التثبيت على Android") {
                    Text(
                        "اضغط «تثبيت الشهادة» واختر CA certificate ثم وافق على تحذير النظام. " +
                            "Chrome يثق بشهادات المستخدم المثبتة بهذه الطريقة. بعد التثبيت أعد تشغيل Chrome.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onInstallCa,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.VerifiedUser, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("تثبيت الشهادة في النظام")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { vm.saveCaToDownloads() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Download, null, Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("حفظ")
                            }
                            OutlinedButton(
                                onClick = { vm.shareCa() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Share, null, Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("مشاركة")
                            }
                            OutlinedButton(
                                onClick = { vm.copyCaPem() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.ContentCopy, null, Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("PEM")
                            }
                        }
                    }
                    Callout(
                        "المسار في Oppo/ColorOS: الإعدادات ← كلمات المرور والأمان ← الخصوصية ← " +
                            "شهادات النظام ← تثبيت شهادة ← CA certificate. قد يختلف الاسم قليلًا حسب الإصدار.",
                        title = "أين أجد التثبيت؟",
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Callout(
                        "لا تحذف الشهادة من الإعدادات وأنت تستخدم VPN؛ وإذا أعدت إنشاءها ستظهر تحذيرات " +
                            "في Chrome حتى تثبّت النسخة الجديدة.",
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                SectionCard(title = "الشهادة بصيغة PEM") {
                    MonoBlock(ca.pem)
                    Text(
                        "هذه هي الشهادة العامة فقط. المفتاح الخاص يبقى مشفّرًا داخل التطبيق ولا يُصدَّر أبدًا.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "استخدم الشهادة على جهازك فقط وللموقع الذي تملك حسابًا عليه أو لديك إذن صريح باختباره.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
