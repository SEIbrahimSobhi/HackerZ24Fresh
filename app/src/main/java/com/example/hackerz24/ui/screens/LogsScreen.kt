package com.example.hackerz24.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.hackerz24.core.LogBus
import com.example.hackerz24.ui.HackerZ24ViewModel
import com.example.hackerz24.ui.components.Callout
import com.example.hackerz24.ui.components.EmptyState
import com.example.hackerz24.ui.components.HzScaffold

@Composable
fun LogsScreen(
    vm: HackerZ24ViewModel,
    onMenu: () -> Unit
) {
    val logs by LogBus.logs.collectAsState()
    HzScaffold(
        title = "سجل التشخيص (${logs.size})",
        onMenu = onMenu,
        actions = {
            IconButton(onClick = {
                vm.copyText(logs.joinToString("\n") { "${it.time()} [${it.tag}] ${it.text}" }, "تم نسخ السجل")
            }) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ السجل")
            }
            IconButton(onClick = { LogBus.clear() }) {
                Icon(Icons.Outlined.Delete, contentDescription = "مسح السجل")
            }
        }
    ) { padding ->
        if (logs.isEmpty()) {
            Column(Modifier.padding(padding)) {
                EmptyState(
                    title = "السجل فارغ",
                    body = "ستظهر هنا رسائل الشهادة والوكيل وVPN وأخطاء الويب."
                )
                Callout(
                    "إذا أغلق التطبيق نفسه، أعد فتحه وانسخ هذا السجل قبل أي محاولة أخرى.",
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                items(logs.asReversed()) { entry ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp)
                    ) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text(
                                entry.time(),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "  [${entry.tag}]",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            entry.text,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(top = 6.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }
        }
    }
}
