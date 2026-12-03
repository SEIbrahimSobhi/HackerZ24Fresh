package com.example.hackerz24.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.hackerz24.model.CapturedSession
import com.example.hackerz24.ui.HackerZ24ViewModel
import com.example.hackerz24.ui.sessions.SessionFilter
import com.example.hackerz24.ui.sessions.SessionQuery
import com.example.hackerz24.ui.components.Callout
import com.example.hackerz24.ui.components.EmptyState
import com.example.hackerz24.ui.components.HzScaffold
import com.example.hackerz24.ui.components.KeyValueRow
import com.example.hackerz24.ui.components.Pill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionsScreen(
    vm: HackerZ24ViewModel,
    state: HackerZ24ViewModel.Ui,
    onMenu: () -> Unit,
    onImportFile: () -> Unit,
    onOpenDetail: (String) -> Unit,
) {
    var importOpen by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }
    var pendingSwitch by remember { mutableStateOf<CapturedSession?>(null) }
    var pendingShare by remember { mutableStateOf<CapturedSession?>(null) }
    var renameTarget by remember { mutableStateOf<CapturedSession?>(null) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(SessionFilter.ALL) }

    val visible = remember(state.sessions, query, filter) {
        SessionQuery.apply(state.sessions, query, filter)
    }
    val filtering = query.isNotBlank() || filter != SessionFilter.ALL
    val title = if (filtering) {
        "الجلسات (${visible.size}/${state.sessions.size})"
    } else {
        "الجلسات (${state.sessions.size})"
    }

    HzScaffold(
        title = title,
        onMenu = onMenu,
        actions = {
            IconButton(onClick = onImportFile) {
                Icon(Icons.Outlined.UploadFile, contentDescription = "استيراد ملف")
            }
            IconButton(onClick = { importOpen = true }) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = "لصق JSON")
            }
            IconButton(onClick = { vm.exportAllSessions() }) {
                Icon(Icons.Outlined.Download, contentDescription = "تصدير الكل")
            }
            IconButton(onClick = { confirmClear = true }) {
                Icon(Icons.Outlined.Delete, contentDescription = "مسح الكل")
            }
        }
    ) { padding ->
        if (state.sessions.isEmpty()) {
            Column(Modifier.padding(padding)) {
                EmptyState(
                    title = "لا توجد جلسات بعد",
                    body = "سجّل الدخول من المتصفح الداخلي، أو شغّل VPN وافتح Chrome. " +
                        "سيظهر هنا mdk (الثابت) والكوكيز تلقائيًا."
                )
                Callout(
                    "التقاط WebView يعمل دون VPN. التقاط Chrome يحتاج الشهادة + VPN.",
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "search") {
                    SearchAndFilters(
                        query = query,
                        filter = filter,
                        onQuery = { query = it },
                        onFilter = { filter = it },
                    )
                }
                if (visible.isEmpty()) {
                    item(key = "no-results") {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("لا توجد جلسات مطابقة", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "جرّب كلمة بحث أخرى أو أعد ضبط الفلاتر.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(onClick = {
                                query = ""
                                filter = SessionFilter.ALL
                            }) { Text("إعادة ضبط البحث") }
                        }
                    }
                }
                items(visible, key = { it.id }) { session ->
                    SessionCard(
                        session = session,
                        showAdvanced = state.showAdvanced,
                        onApply = {
                            if (state.confirmSessionSwitch &&
                                state.activeSessionId != null &&
                                state.activeSessionId != session.id
                            ) {
                                pendingSwitch = session
                            } else {
                                vm.switchSession(session)
                            }
                        },
                        onDetail = { onOpenDetail(session.id) },
                        onCopy = { vm.copySession(session) },
                        onShare = {
                            if (state.warnBeforeShare) pendingShare = session else vm.shareSession(session)
                        },
                        onExport = { vm.exportSession(session) },
                        onRename = { renameTarget = session },
                        onDelete = { vm.deleteSession(session.id) }
                    )
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }

    if (importOpen) {
        AlertDialog(
            onDismissRequest = { importOpen = false },
            title = { Text("استيراد جلسات") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "الصق JSON تم تصديره من هذا التطبيق. لا يقرأ التطبيق الحافظة تلقائيًا.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it },
                        minLines = 6,
                        maxLines = 10,
                        label = { Text("JSON") },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.importSessions(importText)
                    importText = ""
                    importOpen = false
                }) { Text("استيراد") }
            },
            dismissButton = {
                TextButton(onClick = { importOpen = false }) { Text("إلغاء") }
            }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("مسح كل الجلسات؟") },
            text = { Text("لا يمكن التراجع. صدّر نسخة أولًا إذا تحتاجها.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.clearSessions()
                    confirmClear = false
                }) { Text("مسح") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("إلغاء") }
            }
        )
    }

    pendingSwitch?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingSwitch = null },
            title = { Text("تبديل الجلسة النشطة؟") },
            text = {
                Text(
                    "سيتم مسح كوكيز وبيانات المتصفح الداخلي للجلسة الحالية، ثم تطبيق جلسة " +
                        "${target.site} فقط. هذا يمنع خلط الحسابات. الجلسات المحفوظة لا تُحذف."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.switchSession(target)
                    pendingSwitch = null
                }) { Text("تبديل") }
            },
            dismissButton = {
                TextButton(onClick = { pendingSwitch = null }) { Text("إلغاء") }
            }
        )
    }

    pendingShare?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingShare = null },
            title = { Text("مشاركة ملف الجلسة؟") },
            text = {
                Text(
                    "الملف يحتوي على mdk والكوكيز وبيانات الدخول الخاصة بك. " +
                        "شاركه فقط مع جهازك أنت أو مع شخص تثق به تمامًا. " +
                        "إغلاق VPN بعد الالتقاط لا يلغي صلاحية هذه البيانات."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.shareSession(target)
                    pendingShare = null
                }) { Text("مشاركة") }
            },
            dismissButton = {
                TextButton(onClick = { pendingShare = null }) { Text("إلغاء") }
            }
        )
    }

    renameTarget?.let { target ->
        var name by remember(target.id) { mutableStateOf(target.label) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("تسمية الجلسة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        label = { Text("اسم الجلسة") },
                        placeholder = { Text("مثال: حسابي — الفصل الأول") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "الاسم يُحفظ محليًا ويظهر في القائمة والملفات المصدّرة. " +
                            "اتركه فارغًا لاستخدام mdk أو معرّف الجلسة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.renameSession(target.id, name)
                    renameTarget = null
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("إلغاء") }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchAndFilters(
    query: String,
    filter: SessionFilter,
    onQuery: (String) -> Unit,
    onFilter: (SessionFilter) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            singleLine = true,
            label = { Text("بحث") },
            placeholder = { Text("الاسم، mdk، رقم الهوية، الموقع") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQuery("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = "مسح البحث")
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val options = listOf(
                SessionFilter.ALL to "الكل",
                SessionFilter.CHROME_VPN to "Chrome / VPN",
                SessionFilter.WEBVIEW to "WebView",
                SessionFilter.WITH_MDK to "مع mdk",
                SessionFilter.WITHOUT_MDK to "بدون mdk",
            )
            options.forEach { (option, label) ->
                FilterChip(
                    selected = filter == option,
                    onClick = { onFilter(option) },
                    label = { Text(label) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionCard(
    session: CapturedSession,
    showAdvanced: Boolean,
    onApply: () -> Unit,
    onDetail: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Pill(session.sourceLabel(), MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f)) {
                    Text(
                        session.displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        session.site,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    SimpleDateFormat("MM-dd HH:mm", Locale.US).format(Date(session.capturedAtMillis)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (session.deviceKey.isNotBlank()) {
                KeyValueRow("mdk / device_key", session.deviceKey, mono = true, maxLines = 2)
            }
            if (showAdvanced && session.deviceId.isNotBlank()) {
                KeyValueRow("device_id (متغير)", session.deviceId, mono = true, maxLines = 1)
            }
            if (session.deviceKey.isBlank()) {
                Text(
                    "لم يُلتقط mdk بعد — الجلسة تحتوي كوكيز/بيانات دخول فقط.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (session.hasLogin) Pill("login", MaterialTheme.colorScheme.tertiary)
                if (session.cookies.isNotEmpty()) Pill("${session.cookies.size} كوكيز", MaterialTheme.colorScheme.secondary)
                if (session.userAgent.isNotBlank()) Pill("UA", MaterialTheme.colorScheme.onSurfaceVariant)
                if (session.fields.isNotEmpty()) Pill("${session.fields.size} حقل", MaterialTheme.colorScheme.primary)
            }

            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (session.url.isNotBlank()) KeyValueRow("URL", session.url, mono = true)
                if (session.userAgent.isNotBlank()) KeyValueRow("User-Agent", session.userAgent, mono = true)
                if (session.deviceType.isNotBlank()) KeyValueRow("device_type", session.deviceType, mono = true)
                if (session.osVersion.isNotBlank()) KeyValueRow("os_version", session.osVersion, mono = true)
                if (session.numId.isNotBlank()) KeyValueRow("num_id", session.numId, mono = true)
                if (session.password.isNotBlank()) KeyValueRow("password", "•••••••• (محفوظة محليًا)", mono = true)
                if (session.cookies.isNotEmpty()) {
                    KeyValueRow(
                        "Cookies",
                        session.cookies.joinToString("\n") { "${it.name}${if (it.domain.isNotBlank()) " @${it.domain}" else ""}" },
                        mono = true,
                        maxLines = 8
                    )
                }
                if (session.fields.isNotEmpty()) {
                    KeyValueRow(
                        "Fields",
                        session.fields.entries.joinToString("\n") { "${it.key} = ${it.value.take(120)}" },
                        mono = true,
                        maxLines = 10
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedButton(onClick = onApply) {
                    Icon(Icons.Outlined.PlayArrow, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("تطبيق / تبديل")
                }
                OutlinedButton(onClick = onDetail) {
                    Icon(Icons.Outlined.Article, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("تفاصيل")
                }
                OutlinedButton(onClick = onCopy) {
                    Icon(Icons.Outlined.ContentCopy, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("نسخ")
                }
                OutlinedButton(onClick = onShare) {
                    Icon(Icons.Outlined.Share, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("مشاركة")
                }
                OutlinedButton(onClick = onExport) {
                    Icon(Icons.Outlined.Download, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("حفظ")
                }
                OutlinedButton(onClick = onRename) {
                    Icon(Icons.Outlined.Edit, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("تسمية")
                }
                OutlinedButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("حذف")
                }
            }
        }
    }
}
