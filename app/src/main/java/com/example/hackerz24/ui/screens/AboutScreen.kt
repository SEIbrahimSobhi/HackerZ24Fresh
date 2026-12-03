package com.example.hackerz24.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.hackerz24.ui.HackerZ24ViewModel
import com.example.hackerz24.ui.components.Callout
import com.example.hackerz24.ui.components.HzScaffold
import com.example.hackerz24.ui.components.KeyValueRow
import com.example.hackerz24.ui.components.PageColumn
import com.example.hackerz24.ui.components.SectionCard

@Composable
fun AboutScreen(
    vm: HackerZ24ViewModel,
    onMenu: () -> Unit
) {
    HzScaffold(title = "حول التطبيق", onMenu = onMenu) { padding ->
        PageColumn(Modifier.padding(padding)) {
            Text(
                "HACKER Z24",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "أداة محلية لدراسة ربط الجهاز (device binding) على بوابة الطالب.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SectionCard(title = "ما يفعله") {
                Text(
                    "• متصفح داخلي بواجهة تشبه Chrome مع التقاط تلقائي للنماذج والكوكيز وmdk (المعرّف الثابت).\n" +
                        "• VPN محلي + وكيل HTTPS على 127.0.0.1 لالتقاط حركة Chrome بعد تثبيت CA.\n" +
                        "• إدارة الشهادة وتصديرها وتثبيتها.\n" +
                        "• تخزين الجلسات مشفّرًا، وتبديلها بأمان، وتصديرها/مشاركتها/استيرادها بين الأجهزة.\n" +
                        "• إغلاق VPN تلقائيًا بعد التقاط mdk (يمكن إيقافه من الإعدادات).",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            SectionCard(title = "الأمان") {
                KeyValueRow("التخزين", "AES-256-GCM + Android Keystore", mono = true)
                KeyValueRow("CA", "مفتاح خاص مشفّر داخل التطبيق", mono = true)
                KeyValueRow("الاتصال", "127.0.0.1 فقط", mono = true)
                KeyValueRow("الحافظة", "لا قراءة تلقائية إطلاقًا", mono = true)
                Callout(
                    "لا يوجد سيرفر تابع للتطبيق. الوكيل يعمل داخل الجهاز ويتصل مباشرة بالموقع المستهدف.",
                    color = MaterialTheme.colorScheme.primary
                )
            }

            SectionCard(title = "إخلاء المسؤولية") {
                Text(
                    "استخدم التطبيق على حسابك الشخصي أو على نظام لديك إذن كتابي صريح باختباره. " +
                        "لا تستخدمه لاعتراض اتصالات أشخاص آخرين. أنت مسؤول عن الالتزام بقوانين بلدك " +
                        "وبسياسات المؤسسة.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            SectionCard(title = "بناء نسخة جديدة") {
                Text(
                    "المشروع على GitHub: SEIbrahimSobhi/HackerZ24Fresh\n" +
                        "يتطلب JDK 17 وAndroid SDK 35. راجع README لأوامر Kali كاملة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = { vm.openUrlExternally("https://github.com/SEIbrahimSobhi/HackerZ24Fresh") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("فتح صفحة المشروع") }
            }

            Text(
                "الإصدار 1.1.0 · Hacker Z24",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
