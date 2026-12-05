package com.example.hackerz24.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.hackerz24.ui.HackerZ24ViewModel
import com.example.hackerz24.ui.components.Callout
import com.example.hackerz24.ui.components.HzScaffold
import com.example.hackerz24.ui.components.PageColumn
import com.example.hackerz24.ui.components.SectionCard
import com.example.hackerz24.ui.components.StepHeader

@Composable
fun GuideScreen(
    vm: HackerZ24ViewModel,
    onMenu: () -> Unit
) {
    HzScaffold(title = "الدليل الكامل", onMenu = onMenu) { padding ->
        PageColumn(Modifier.padding(padding)) {
            Callout(
                "هذا الدليل مكتوب لجهاز Oppo A78 يعمل بـ ColorOS. الخطوات تختلف قليلًا في أسماء " +
                    "القوائم بين إصدارات Android، لكن الترتيب واحد.",
                title = "قبل أن تبدأ",
                color = MaterialTheme.colorScheme.secondary
            )
            Callout(
                "لجهاز Oppo تحديدًا: افتح «دليل Oppo / ColorOS» من القائمة الجانبية. فيه مسارات " +
                    "ColorOS 12/13/14 للشهادة، ومنع قتل VPN، وأزرار تفتح إعدادات النظام مباشرة.",
                title = "دليل مخصص",
                color = MaterialTheme.colorScheme.tertiary
            )

            SectionCard(title = "1. التشغيل الأول") {
                Text(
                    "اسمح بالكاميرا والإشعارات عند طلبها. الكاميرا مطلوبة لصفحات البوابة التي تطلب صورة " +
                        "أو مسحًا، والإشعارات لإظهار أن الالتقاط يعمل في الخلفية.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "لا يوجد في التطبيق أي قراءة للحافظة أو «لصق ذكي». كل ما يظهر في الجلسات جاء من " +
                        "صفحة الويب نفسها.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SectionCard(title = "2. ثبّت الشهادة (مرة واحدة)") {
                StepHeader(1, "افتح شاشة الشهادة")
                Text("من القائمة الجانبية اختر «الشهادة». انتظر ثانية حتى تُنشأ.")
                StepHeader(2, "اضغط «تثبيت الشهادة في النظام»")
                Text("ستفتح شاشة Android. اختر CA certificate ثم Install anyway / موافق.")
                StepHeader(3, "تحقق من التثبيت")
                Text(
                    "الإعدادات ← الأمان ← الشهادات ← شهادات المستخدم. يجب أن ترى " +
                        "«Hacker Z24 Local CA». أعد تشغيل Chrome بعدها.",
                    style = MaterialTheme.typography.bodySmall
                )
                Callout(
                    "إن رفض ColorOS التثبيت: افتح الإعدادات ← كلمات المرور والأمان ← الخصوصية ← " +
                        "شهادات النظام ← تثبيت شهادة. بعض الإصدارات تحتاج قفل شاشة (PIN/بصمة) قبل السماح.",
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            SectionCard(title = "3. شغّل VPN") {
                Text(
                    "من «VPN والالتقاط» اضغط «تشغيل VPN». وافق على نافذة «طلب اتصال VPN». " +
                        "هذا VPN محلي: يعيد توجيه Chrome فقط إلى وكيل 127.0.0.1، ولا يرسل بياناتك إلى أي خادم خارجي.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "إذا كنت على Android 9 أو أقدم استخدم «الوكيل فقط» ثم: Wi-Fi ← الشبكة الحالية ← " +
                        "تعديل ← Proxy ← Manual ← 127.0.0.1 والمنفذ 8888.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Callout(
                    "لا تفتح Chrome تلقائيًا من التطبيق. بعد تشغيل VPN اضغط «فتح Chrome» بنفسك.",
                    color = MaterialTheme.colorScheme.primary
                )
            }

            SectionCard(title = "4. سجّل الدخول من Chrome") {
                Text(
                    "افتح https://student.metmans.edu.eg وسجّل الدخول بشكل طبيعي. كل طلب POST أو " +
                        "استجابة فيها mdk (أو device_key / met_device_key) وكوكيز سيُلتقط تلقائيًا. " +
                        "لا تحتاج إلى نسخ أو لصق أي قيمة.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "إذا كانت البوابة تفتح تطبيقًا آخر أو WebView داخل تطبيق، فالالتقاط لن يراها. " +
                        "استخدم Chrome نفسه.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Callout(
                    "بعد سحب mdk بنجاح يُغلق VPN تلقائيًا (يمكن إيقاف هذا الخيار من الإعدادات). " +
                        "هذا يترك Chrome يعمل بشكل طبيعي بعد الالتقاط.",
                    title = "إغلاق تلقائي",
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            SectionCard(title = "5. تحقق ثم استخدم الجلسة") {
                Text(
                    "افتح «الجلسات». الجلسة الجيدة تحتوي mdk (المعرّف الثابت) مع الكوكيز وUser-Agent. " +
                        "اضغط «تطبيق / تبديل» لإعادة حقنها في المتصفح الداخلي، أو «نسخ»/«حفظ»/«مشاركة» لأخذ JSON.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "«تبديل» يمسح كوكيز وبيانات الجلسة الحالية أولًا ثم يطبّق الجلسة الجديدة، حتى لا تختلط " +
                        "الحسابات. «تطبيق» داخل التطبيق يخص WebView فقط، وليس Chrome الخارجي.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "device_id لا يظهر في الوضع العادي لأنه يتغير دائمًا. mdk هو الأساس. " +
                        "أي ملف تصدير أو مشاركة لا يحتوي device_id.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Callout(
                    "لنقل الجلسة إلى هاتف آخر: «مشاركة/حفظ» الملف، أرسله، ثم من الهاتف الآخر " +
                        "افتح «الجلسات ← استيراد ملف». الملف يحتوي أسرارًا، شاركه فقط مع نفسك أو من تثق به.",
                    title = "مشاركة بين الأجهزة",
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            SectionCard(title = "6. الإيقاف والتنظيف") {
                Text(
                    "أوقف الالتقاط من زر «إيقاف» أو من إشعار الخدمة. لمسح الكوكيز والبيانات المؤقتة " +
                        "استخدم «الإعدادات ← مسح بيانات المتصفح». الشهادة تبقى مثبتة حتى تحذفها من إعدادات Android.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            SectionCard(title = "7. تحذير «الاتصال غير خاص» في Chrome") {
                Text(
                    "هذا التحذير يظهر عندما لا يثق Chrome بالشهادة. لا تحله بالضغط على " +
                        "«متابعة إلى الموقع (غير آمن)» كل مرة؛ بل ثبّت الشهادة صحيحة.",
                    style = MaterialTheme.typography.bodyMedium
                )
                StepHeader(1, "تأكد أنك ثبّت الشهادة كـ CA")
                Text("الإعدادات ← الأمان ← التشفير وبيانات الاعتماد ← شهادات المستخدم ← شهادة CA.")
                StepHeader(2, "أغلق Chrome تمامًا")
                Text("من التطبيقات الحديثة اسحب Chrome للأعلى لإغلاقه، لا تضغط Home فقط.")
                StepHeader(3, "شغّل VPN ثم افتح Chrome من الزر")
                Text("اضغط «فتح Chrome» داخل التطبيق بعد تشغيل VPN.")
                StepHeader(4, "سجّل الدخول وتحقق")
                Text(
                    "إذا استمر التحذير: احذف الشهادة القديمة من شهادات المستخدم، أعد تثبيت شهادة " +
                        "Hacker Z24 الحالية، ثم أعد خطوة 2 و3.",
                    style = MaterialTheme.typography.bodySmall
                )
                Callout(
                    "لا يتخطى التطبيق أخطاء TLS عمدًا. التحذير مؤشر أمان حقيقي؛ الحل الصحيح هو شهادة " +
                        "موثوقة وإعادة تشغيل Chrome، وليس تجاهل التحذير.",
                    color = MaterialTheme.colorScheme.error
                )
            }

            SectionCard(title = "8. إذا لم يعمل شيء") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("• لا التقاط من Chrome: الشهادة غير مثبتة، أو VPN متوقف، أو Chrome لم يُعد تشغيله.")
                    Text("• تحذير شهادة في Chrome: النسخة المثبتة قديمة؛ ثبّت الشهادة الحالية ثم أعد التشغيل.")
                    Text("• VPN ينقطع عند قفل الشاشة: إعدادات البطارية ← Hacker Z24 ← السماح بالعمل في الخلفية.")
                    Text("• «تعذر بدء الوكيل»: غيّر المنفذ من شاشة VPN ثم أعد المحاولة.")
                    Text("• تطبيق يغلق: افتح «السجل» وانسخ آخر 20 سطرًا.")
                    Text(
                        "• الطلبات لا تظهر: بعض الصفحات تستخدم Service Worker أو WebSocket؛ " +
                            "أعد تحميل الصفحة وسجّل الدخول مرة أخرى.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Callout(
                "كل شيء محلي. لا يوجد سيرفر خارجي ولا رفع للجلسات. استخدم التطبيق على حسابك وبإذن صريح فقط.",
                title = "الخصوصية",
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
