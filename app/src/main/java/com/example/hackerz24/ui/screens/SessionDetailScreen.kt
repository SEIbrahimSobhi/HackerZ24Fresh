package com.example.hackerz24.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.hackerz24.model.Annotation
import com.example.hackerz24.model.CapturedSession
import com.example.hackerz24.model.Cookie
import com.example.hackerz24.session.ApplyOutcome
import com.example.hackerz24.session.ApplyReport
import com.example.hackerz24.ui.components.KeyValueRow

/**
 * Row-level detail screens: every captured value and every cookie gets its own
 * page, with an optional local field the user can fill in. The original value
 * is never overwritten; the annotation is stored separately and encrypted.
 */
object SessionDetailScreen {

    @Composable
    fun SessionOverview(
        session: CapturedSession,
        annotations: Map<String, Annotation>,
        showAdvanced: Boolean,
        report: ApplyReport?,
        onReapply: () -> Unit,
        onValue: (String) -> Unit,
        onCookie: (String) -> Unit,
        onRaw: () -> Unit,
        onEnableAdvanced: () -> Unit,
    ) {
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    "${session.displayTitle} — ${session.capturedAtMillis}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
            item {
                ApplyDiagnosticsCard(session = session, report = report, onReapply = onReapply)
            }
            item {
                RawEntryCard(
                    showAdvanced = showAdvanced,
                    onOpenRaw = onRaw,
                    onEnableAdvanced = onEnableAdvanced,
                )
            }
            items(session.fields.toList().filter { (key, _) ->
                showAdvanced || !key.equals("device_id", true)
            }) { (key, value) ->
                DetailRow(
                    title = key,
                    value = value,
                    annotated = annotations.containsKey(key),
                    onClick = { onValue(key) },
                )
            }
            item { Text("الكوكيز", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp)) }
            items(session.cookies) { cookie ->
                DetailRow(
                    title = "${cookie.name} @ ${cookie.domain}",
                    value = cookie.value,
                    annotated = annotations.containsKey("cookie:${cookie.name}@${cookie.domain}"),
                    onClick = { onCookie("${cookie.name}@${cookie.domain}") },
                )
            }
        }
    }

    @Composable
    private fun RawEntryCard(
        showAdvanced: Boolean,
        onOpenRaw: () -> Unit,
        onEnableAdvanced: () -> Unit,
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("البيانات الخام", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (showAdvanced) {
                        "عرض كل الحقول والكوكيز كما خُزّنت، بما فيها device_id. " +
                            "القيم الحساسة مخفية حتى تطلب إظهارها."
                    } else {
                        "لعرض JSON الخام (بما فيه device_id والحقول غير المعروفة) " +
                            "فعّل «الحقول المتقدمة». تبقى القيم الحساسة مخفية افتراضيًا."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = if (showAdvanced) onOpenRaw else onEnableAdvanced,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (showAdvanced) "فتح العرض الخام" else "تفعيل الوضع المتقدم")
                }
            }
        }
    }

    @Composable
    private fun ApplyDiagnosticsCard(
        session: CapturedSession,
        report: ApplyReport?,
        onReapply: () -> Unit,
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("تشخيص التطبيق", style = MaterialTheme.typography.titleMedium)
                val own = report?.takeIf { it.sessionId == session.id }
                if (own == null) {
                    Text(
                        "لم تُطبَّق هذه الجلسة بعد على المتصفح الداخلي. " +
                            "استخدم الزر أدناه لتطبيقها مع تنظيف بيانات المتصفح القديمة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val color = when (own.outcome) {
                        ApplyOutcome.APPLIED -> MaterialTheme.colorScheme.primary
                        ApplyOutcome.PARTIAL -> MaterialTheme.colorScheme.tertiary
                        ApplyOutcome.FAILED -> MaterialTheme.colorScheme.error
                    }
                    Text(
                        "آخر تطبيق: ${own.outcomeLabel()}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = color,
                    )
                    KeyValueRow(
                        "الكوكيز",
                        "${own.cookiesPlanned} مطلوبة · ${own.cookiesAccepted} مقبولة · " +
                            "${own.cookiesVisible} ظاهرة",
                    )
                    if (!own.userAgentApplied) {
                        KeyValueRow("User-Agent", "غير موجود في الجلسة")
                    }
                    if (own.missingCookies.isNotEmpty()) {
                        KeyValueRow(
                            "كوكيز لم تظهر",
                            own.missingCookies.joinToString("، "),
                            mono = true,
                            maxLines = 3,
                        )
                    }
                    if (own.notes.isNotEmpty()) {
                        Text(
                            own.notes.joinToString("\n") { "• $it" },
                            style = MaterialTheme.typography.bodySmall,
                            color = color,
                        )
                    }
                }
                Button(onClick = onReapply, modifier = Modifier.fillMaxWidth()) {
                    Text("تنظيف وإعادة تطبيق")
                }
            }
        }
    }

    @Composable
    fun ValueDetail(
        session: CapturedSession,
        key: String,
        annotation: Annotation,
        onSave: (String, Boolean) -> Unit,
    ) {
        val isCookie = key.startsWith("cookie:")
        val actualKey = if (isCookie) key.removePrefix("cookie:") else key
        val value = if (isCookie) {
            session.cookies.firstOrNull { "${it.name}@${it.domain}" == actualKey }?.value.orEmpty()
        } else {
            session.fields[actualKey].orEmpty()
        }
        var note by remember(key, annotation.note) { mutableStateOf(annotation.note) }
        var enabled by remember(key, annotation.enabled) { mutableStateOf(annotation.enabled) }

        Column(
            Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (isCookie) "كوكي: $actualKey" else "قيمة: $actualKey",
                style = MaterialTheme.typography.titleLarge,
            )
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    value,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(14.dp),
                )
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("إدخالك الخاص (اختياري)") },
                placeholder = { Text("مثال: كلمة مرور أو رقم إضافي") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("تضمين إدخالك عند تطبيق الجلسة", modifier = Modifier.weight(1f))
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }
            Button(onClick = { onSave(note, enabled) }, modifier = Modifier.fillMaxWidth()) {
                Text("حفظ")
            }
        }
    }

    @Composable
    private fun DetailRow(
        title: String,
        value: String,
        annotated: Boolean,
        onClick: () -> Unit,
    ) {
        Surface(
            onClick = onClick,
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    if (annotated) Text("✎", color = MaterialTheme.colorScheme.primary)
                }
                Text(
                    value,
                    maxLines = 1,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
