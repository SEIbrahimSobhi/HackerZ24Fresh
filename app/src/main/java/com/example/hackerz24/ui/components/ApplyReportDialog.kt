package com.example.hackerz24.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.hackerz24.model.CapturedSession
import com.example.hackerz24.session.ApplyOutcome
import com.example.hackerz24.session.ApplyReport
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Explains the result of replaying a captured session into the internal
 * browser: how many cookies were accepted, whether the UA was applied, and
 * what to do when something failed.
 */
@Composable
fun ApplyReportDialog(
    report: ApplyReport,
    session: CapturedSession?,
    onReapply: (CapturedSession) -> Unit,
    onOpenPortal: () -> Unit,
    onDismiss: () -> Unit,
) {
    val color = when (report.outcome) {
        ApplyOutcome.APPLIED -> MaterialTheme.colorScheme.primary
        ApplyOutcome.PARTIAL -> MaterialTheme.colorScheme.tertiary
        ApplyOutcome.FAILED -> MaterialTheme.colorScheme.error
    }
    val triggerLabel = when (report.trigger) {
        "auto" -> "تلقائي بعد الالتقاط"
        "switch" -> "تبديل جلسة"
        else -> "تطبيق يدوي"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("نتيجة تطبيق الجلسة", fontWeight = FontWeight.Bold)
                Text(
                    "${report.outcomeLabel()} · $triggerLabel · " +
                        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(report.atMillis)),
                    style = MaterialTheme.typography.labelMedium,
                    color = color,
                )
            }
        },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KeyValueRow(
                    "الكوكيز",
                    "${report.cookiesPlanned} مطلوبة · ${report.cookiesAccepted} مقبولة · " +
                        "${report.cookiesVisible} ظاهرة في المتصفح",
                )
                KeyValueRow("mdk / device_key", report.deviceKey.ifBlank { "لم يُلتقط" }, mono = true)
                KeyValueRow(
                    "User-Agent",
                    if (report.userAgentApplied) "مطبّق من الجلسة" else "غير موجود في الجلسة",
                )
                KeyValueRow(
                    "الصفحة",
                    "${report.targetUrl} (${if (report.navigation == "reload") "إعادة تحميل" else "فتح جديد"})",
                    mono = true,
                    maxLines = 2,
                )
                if (report.missingCookies.isNotEmpty()) {
                    KeyValueRow(
                        "كوكيز لم تظهر",
                        report.missingCookies.joinToString("، "),
                        mono = true,
                        maxLines = 3,
                    )
                }
                if (report.notes.isNotEmpty()) {
                    Callout(
                        text = report.notes.joinToString("\n") { "• $it" },
                        color = color,
                        title = "التشخيص",
                    )
                } else if (report.outcome == ApplyOutcome.APPLIED) {
                    Callout(
                        text = "الكوكيز وبصمة المتصفح وصلت إلى المتصفح الداخلي. " +
                            "إذا ظهرت صفحة تسجيل الدخول فقد تكون الجلسة منتهية على الخادم.",
                        color = color,
                    )
                }
                OutlinedButton(
                    onClick = onOpenPortal,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("فتح البوابة الآن")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { session?.let(onReapply) },
                enabled = session != null,
            ) {
                Text(if (session != null) "تنظيف وإعادة تطبيق" else "لا توجد جلسة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        },
    )
}
