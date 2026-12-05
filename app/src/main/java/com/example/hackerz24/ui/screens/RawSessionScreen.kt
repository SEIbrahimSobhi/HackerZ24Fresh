package com.example.hackerz24.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.hackerz24.model.CapturedSession
import com.example.hackerz24.model.SessionJson
import com.example.hackerz24.ui.components.Callout
import com.example.hackerz24.ui.components.KeyValueRow
import com.example.hackerz24.ui.components.SectionCard

/**
 * Raw inspector for one session: the same JSON shape a full export contains,
 * with every key visible. Values are masked until the user explicitly asks to
 * reveal them, and copying/exporting the real values always goes through a
 * confirmation dialog. Nothing here runs automatically.
 */
@Composable
fun RawSessionScreen(
    session: CapturedSession,
    onCopySafe: () -> Unit,
    onCopyRaw: () -> Unit,
    onExportRaw: (share: Boolean) -> Unit,
) {
    var revealed by remember(session.id) { mutableStateOf(false) }
    var confirmReveal by remember { mutableStateOf(false) }
    var confirmCopy by remember { mutableStateOf(false) }
    var confirmExport by remember { mutableStateOf<Boolean?>(null) }

    val redacted = remember(session) { SessionJson.redactedRawText(session) }
    val full = remember(session) { SessionJson.rawText(session) }
    val text = if (revealed) full else redacted

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(Modifier.padding(top = 12.dp)) {
                Text(
                    "البيانات الخام — ${session.displayTitle}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "نسخة خام كاملة تشمل device_id، ولا تُصدَّر أو تُشارك تلقائيًا.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Callout(
                "هذه الشاشة تعرض أسرار الجلسة: mdk، الكوكيز، كلمة المرور ورقم الهوية. " +
                    "القيم مخفية افتراضيًا، وأي نسخ أو حفظ للأسرار يحتاج تأكيدًا صريحًا. " +
                    "لا تشارك الملف إلا مع جهازك أنت.",
                color = MaterialTheme.colorScheme.error,
                title = "تحذير — أسرار",
            )
        }
        item {
            SectionCard(title = "ملخص") {
                KeyValueRow("الحقول", session.fields.size.toString())
                KeyValueRow("الكوكيز", session.cookies.size.toString())
                KeyValueRow("mdk", if (session.deviceKey.isBlank()) "غير موجود" else "موجود")
                KeyValueRow("device_id", if (session.deviceId.isBlank()) "غير موجود" else "موجود")
                KeyValueRow("المصدر", session.sourceLabel())
                KeyValueRow("وقت الالتقاط", session.capturedAtMillis.toString(), mono = true)
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { if (revealed) revealed = false else confirmReveal = true },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (revealed) "إخفاء القيم" else "إظهار القيم")
                }
                OutlinedButton(onClick = onCopySafe, modifier = Modifier.weight(1f)) {
                    Text("نسخ آمن")
                }
            }
            if (revealed) {
                Text(
                    "الأسرار ظاهرة الآن على الشاشة. أوقف العرض قبل ترك الهاتف.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                SelectionContainer {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp),
                    ) {
                        Text(
                            text,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        item {
            SectionCard(title = "تصدير يدوي فقط") {
                Text(
                    "لا يوجد تصدير خام تلقائي. كل زر هنا يفتح تأكيدًا، والملف الناتج " +
                        "يحتوي الأسرار كاملة وغير مشفّر ما لم تختر التصدير المشفّر من قائمة الجلسات.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = { confirmCopy = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("نسخ الخام مع الأسرار") }
                OutlinedButton(
                    onClick = { confirmExport = false },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("حفظ ملف خام") }
                OutlinedButton(
                    onClick = { confirmExport = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("مشاركة ملف خام") }
            }
        }
        item { Box(Modifier.height(20.dp)) }
    }

    if (confirmReveal) {
        AlertDialog(
            onDismissRequest = { confirmReveal = false },
            title = { Text("إظهار الأسرار؟") },
            text = {
                Text(
                    "ستظهر كلمة المرور وقيم الكوكيز ورقم الهوية وdevice_id على الشاشة. " +
                        "تأكد أنه لا أحد ينظر إلى الشاشة."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    revealed = true
                    confirmReveal = false
                }) { Text("إظهار") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReveal = false }) { Text("إلغاء") }
            },
        )
    }

    if (confirmCopy) {
        SecretConfirmDialog(
            title = "نسخ البيانات الخام؟",
            body = "سيُنسخ JSON كامل يحتوي mdk والكوكيز وكلمة المرور ورقم الهوية. " +
                "أي تطبيق آخر قد يقرأ الحافظة.",
            confirmLabel = "نسخ مع الأسرار",
            onDismiss = { confirmCopy = false },
            onConfirm = {
                confirmCopy = false
                onCopyRaw()
            },
        )
    }

    confirmExport?.let { share ->
        SecretConfirmDialog(
            title = if (share) "مشاركة ملف خام؟" else "حفظ ملف خام؟",
            body = "الملف سيحتوي الأسرار كاملة (mdk، كوكيز، كلمة مرور، رقم هوية) " +
                "ويكون قابلًا للقراءة. احفظه في مكان آمن واحذفه بعد الاستخدام.",
            confirmLabel = if (share) "مشاركة" else "حفظ",
            onDismiss = { confirmExport = null },
            onConfirm = {
                confirmExport = null
                onExportRaw(share)
            },
        )
    }
}

/** A warning dialog that only enables its action after an explicit checkbox. */
@Composable
private fun SecretConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    var acknowledged by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(body, style = MaterialTheme.typography.bodySmall)
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = acknowledged,
                        onCheckedChange = { acknowledged = it },
                    )
                    Text(
                        "أفهم أن هذا الملف يحتوي أسرارًا وأتحمل مسؤولية حفظه.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = acknowledged, onClick = onConfirm) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}
