package com.example.hackerz24.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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

/**
 * Device-specific guide for the Oppo A78 / ColorOS family. Menu names change
 * between ColorOS 12, 13 and 14, so the important path variants are listed and
 * the buttons open the matching system settings screen directly.
 */
@Composable
fun ColorOsGuideScreen(
    vm: HackerZ24ViewModel,
    onMenu: () -> Unit,
) {
    HzScaffold(title = "دليل Oppo / ColorOS", onMenu = onMenu) { padding ->
        PageColumn(Modifier.padding(padding)) {
            Callout(
                "مخصص لـ Oppo A78 وColorOS 12/13/14 (Android 12–15). أسماء القوائم قد تختلف " +
                    "قليلًا بين الإصدارات؛ ابحث في الإعدادات عن الكلمة المفتاحية المذكورة إن لم تجد المسار.",
                title = "اقرأ أولًا",
                color = MaterialTheme.colorScheme.secondary,
            )

            SectionCard(title = "خطة سريعة لأول مرة") {
                Text("1. ثبّت شهادة CA (قسم 2).", style = MaterialTheme.typography.bodyMedium)
                Text("2. اسمح بالعمل في الخلفية وثبّت التطبيق في شاشة التطبيقات الحديثة (قسم 1).", style = MaterialTheme.typography.bodyMedium)
                Text("3. شغّل VPN، ثم افتح Chrome يدويًا وسجّل الدخول (قسم 3).", style = MaterialTheme.typography.bodyMedium)
                Text("4. بعد ظهور mdk ارجع للتطبيق وتحقق من الجلسة (قسم 6).", style = MaterialTheme.typography.bodyMedium)
                Text("5. احفظ نسخة مشفّرة قبل أي تجربة أخرى (قسم 7).", style = MaterialTheme.typography.bodyMedium)
            }

            SectionCard(title = "1. منع ColorOS من قتل التطبيق وVPN") {
                Text(
                    "ColorOS من أكثر الأنظمة شراسة في تقييد الخلفية. بدون هذه الخطوات قد يعمل VPN " +
                        "دقيقة ثم يختفي بلا رسالة، أو يتوقف الالتقاط بعد قفل الشاشة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StepHeader(1, "السماح بالنشاط في الخلفية")
                Text(
                    "الإعدادات ← التطبيقات ← إدارة التطبيقات ← Hacker Z24 ← استخدام البطارية ← " +
                        "اختر «السماح بالنشاط في الخلفية» (Allow background activity).",
                    style = MaterialTheme.typography.bodyMedium,
                )
                StepHeader(2, "إيقاف تحسين البطارية")
                Text(
                    "الإعدادات ← البطارية ← تحسين البطارية ← قائمة ⋮ ← تحسينات التطبيقات ← " +
                        "Hacker Z24 ← «لا تقم بالتحسين» (Don't optimize).",
                    style = MaterialTheme.typography.bodyMedium,
                )
                StepHeader(3, "قفل التطبيق في Recents")
                Text(
                    "افتح شاشة التطبيقات الحديثة، اضغط مطولًا على بطاقة Hacker Z24 أو اسحبها لأسفل، " +
                        "ثم اختر «قفل» (القفل). هذه العلامة تمنع ColorOS من إغلاقه عند «مسح الكل».",
                    style = MaterialTheme.typography.bodyMedium,
                )
                StepHeader(4, "إيقاف النوم العميق عن التطبيق")
                Text(
                    "الإعدادات ← البطارية ← النوم العميق / Sleep standby optimization ← أوقف التحسين، " +
                        "أو أضف Hacker Z24 إلى قائمة الاستثناءات. بعض إصدارات ColorOS تخفي هذا الخيار " +
                        "داخل «البطارية ← إضافي».",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedButton(
                    onClick = { vm.openAppInfo() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("فتح معلومات التطبيق") }
                OutlinedButton(
                    onClick = { vm.openBatterySettings() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("فتح إعدادات تحسين البطارية") }
                Callout(
                    "إن ظهرت رسالة «تم إيقاف VPN» بعد دقائق من إطفاء الشاشة، فالسبب غالبًا تحسين " +
                        "البطارية أو النوم العميق، وليس التطبيق.",
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }

            SectionCard(title = "2. تثبيت شهادة CA على ColorOS") {
                StepHeader(1, "من داخل التطبيق")
                Text(
                    "القائمة الجانبية ← الشهادة ← «تثبيت الشهادة في النظام». ستفتح شاشة Android: " +
                        "اختر «شهادة CA» (CA certificate) ثم «تثبيت على أي حال» وأدخل PIN الجهاز.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                StepHeader(2, "المسار اليدوي — ColorOS 13/14")
                Text(
                    "الإعدادات ← كلمات المرور والأمان ← الخصوصية ← شهادات النظام ← " +
                        "«تثبيت شهادة» ← «شهادة CA» ← اختر ملف Hacker Z24 ← تثبيت.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                StepHeader(3, "المسار اليدوي — ColorOS 12")
                Text(
                    "الإعدادات ← الأمان ← التشفير وبيانات الاعتماد ← «تثبيت شهادة» ← شهادة CA. " +
                        "إن لم تجد الزر، ابحث في أعلى الإعدادات عن «شهادة» أو «CA».",
                    style = MaterialTheme.typography.bodyMedium,
                )
                StepHeader(4, "التحقق")
                Text(
                    "الإعدادات ← الأمان ← التشفير وبيانات الاعتماد ← شهادات المستخدم. " +
                        "يجب أن ترى «Hacker Z24 Local CA». إن ظهرت شهادة قديمة بنفس الاسم احذفها أولًا.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedButton(
                    onClick = { vm.openSecuritySettings() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("فتح إعدادات الأمان") }
                Callout(
                    "لا تثبت الشهادة كـ «شهادة VPN والتطبيقات» أو «شهادة الجهاز»؛ المطلوب هو " +
                        "«شهادة CA». التثبيت الخاطئ لا يجعل Chrome يثق بالوكيل.",
                    color = MaterialTheme.colorScheme.error,
                )
            }

            SectionCard(title = "3. VPN والوكيل على ColorOS") {
                StepHeader(1, "أغلق Chrome تمامًا أولًا")
                Text(
                    "من شاشة التطبيقات الحديثة اسحب Chrome للأعلى لإغلاقه. تركه في الخلفية يعني أن " +
                        "بعض الطلبات قد لا تمر بالوكيل الجديد.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                StepHeader(2, "شغّل VPN")
                Text(
                    "القائمة الجانبية ← VPN والالتقاط ← «تشغيل VPN» ← وافق على نافذة إذن VPN. " +
                        "ستظهر أيقونة مفتاح في شريط الحالة.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                StepHeader(3, "افتح Chrome يدويًا")
                Text(
                    "اضغط «فتح Chrome» داخل التطبيق أو افتحه من درج التطبيقات. لا تجعله يفتح تلقائيًا " +
                        "قبل اكتمال تشغيل VPN.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                StepHeader(4, "Android 9 أو أقدم — وكيل فقط")
                Text(
                    "استخدم «الوكيل فقط»، ثم: Wi-Fi ← الشبكة الحالية ← تعديل ← خيارات متقدمة ← " +
                        "الوكيل ← يدوي ← المضيف 127.0.0.1 والمنفذ 8888.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedButton(
                    onClick = { vm.openVpnSettings() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("فتح إعدادات VPN") }
                OutlinedButton(
                    onClick = { vm.openWifiSettings() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("فتح إعدادات Wi-Fi") }
                Callout(
                    "بعد التقاط mdk يُغلق VPN تلقائيًا ليعمل Chrome دون عبء الوكيل. " +
                        "لا تعِد تشغيله إلا عند الحاجة لالتقاط جلسة أخرى.",
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            SectionCard(title = "4. تحذير «الاتصال غير خاص» على ColorOS") {
                Text(
                    "التحذير يعني أن Chrome لا يثق بشهادة الوكيل. لا تحله بالضغط على " +
                        "«متابعة إلى الموقع (غير آمن)»؛ هذا يعطّل الحماية ولا يصلح الالتقاط دائمًا.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                StepHeader(1, "تأكد من الشهادة الحالية")
                Text("احذف أي «Hacker Z24 Local CA» قديمة، ثم أعد تثبيت الشهادة من نسخة التطبيق الحالية.")
                StepHeader(2, "أغلق Chrome بالقوة")
                Text(
                    "الإعدادات ← التطبيقات ← إدارة التطبيقات ← Chrome ← «إيقاف قسري»، " +
                        "ثم افتحه من جديد. كافيًا غالبًا إغلاق كل التبويبات من شاشة Recents.",
                )
                StepHeader(3, "تحقق من الوقت والتاريخ")
                Text("الإعدادات ← إضافي ← التاريخ والوقت ← «التاريخ والوقت التلقائي» مفعّل.")
                StepHeader(4, "إن استمر التحذير")
                Text(
                    "أعد تشغيل الهاتف، ثم كرر خطوة الشهادة وفتح Chrome. تأكد أيضًا أنك لا تستخدم " +
                        "شبكة Wi-Fi عليها وكيل آخر أو تطبيق «VPN» منافس.",
                )
                Callout(
                    "ستظل بعض التطبيقات الأخرى ترى الشهادة كغير موثوقة؛ هذا طبيعي لأن شهادات المستخدم " +
                        "لا تُقبل افتراضيًا في كل التطبيقات. المهم هو Chrome.",
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }

            SectionCard(title = "5. قفل التطبيق أثناء الالتقاط") {
                Text(
                    "قفل التطبيق مفعّل افتراضيًا (٣٠ ثانية). عند عودتك من Chrome قد يطلب بصمة أو PIN " +
                        "قبل عرض الجلسة — هذا سلوك الحماية وليس خطأ.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "إن كان يزعجك أثناء التجربة، اجعل المهلة «٥ دقائق» من الإعدادات ← قفل التطبيق، " +
                        "ثم أعدها إلى «فوري» أو «٣٠ ثانية» بعد الانتهاء. زر «اقفل الآن» يقفل فورًا.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Callout(
                    "العرض الخام للأسرار يُعاد إخفاؤه تلقائيًا بعد القفل أو تدوير الشاشة.",
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            SectionCard(title = "6. بعد نجاح الالتقاط") {
                StepHeader(1, "تحقق من الجلسة")
                Text(
                    "القائمة الجانبية ← الجلسات. الجلسة السليمة تحتوي mdk، وكوكيز (PHPSESSID أو ما " +
                        "يشابهها)، وUser-Agent، ووقت التقاط حديث.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                StepHeader(2, "اختبر التطبيق الداخلي")
                Text(
                    "اضغط «تطبيق / تبديل» ثم افتح البوابة داخل المتصفح الداخلي. إن نجح الدخول فالجلسة " +
                        "مكتملة؛ إن فشل راجع أسباب التطبيق في تفاصيل الجلسة.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                StepHeader(3, "خذ نسخة مشفّرة")
                Text(
                    "من بطاقة الجلسة: تصدير ← «تشفير بكلمة مرور». احفظ الملف خارج الهاتف أو في مجلد " +
                        "آمن. النسخة الآمنة للمعاينة فقط ولا تستعيد الجلسة.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                StepHeader(4, "لا تشارك الخام")
                Text(
                    "«النسخة الكاملة» و«الخام» تحتويان أسرارًا. للمشاركة بين أجهزتك استخدم الملف المشفّر " +
                        "وامسح أي نسخة غير مشفّرة بعد الاستخدام.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            SectionCard(title = "7. التثبيت وPlay Protect") {
                Text(
                    "1. اسمح بتثبيت التطبيقات غير المعروفة للتطبيق الذي تفتح منه APK (الملفات أو Chrome): " +
                        "الإعدادات ← التطبيقات ← إدارة التطبيقات ← الملفات ← «تثبيت تطبيقات غير معروفة» ← السماح.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "2. إن ظهر «Play Protect»: اضغط «تثبيت على أي حال» فقط إذا كنت أنت من بنى الملف. " +
                        "لا توقف فحص Play Protect لكل التطبيقات.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "3. إن رفض ColorOS التحديث بسبب اختلاف التوقيع: أزل النسخة القديمة أولًا (ستفقد " +
                        "بياناتها) أو استخدم دائمًا نفس مفتاح التوقيع. الحل النهائي هو نسخة release موقّعة.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Callout(
                    "Play Protect قد يستمر في التحذير من نسخة debug. لا يمكن إزالة ذلك بالكود وحده؛ " +
                        "النسخة الموقّعة ومراجعة Play Console هما الحل الحقيقي.",
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }

            SectionCard(title = "8. أعطال ColorOS الشائعة") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("• VPN يختفي بعد قفل الشاشة: راجع القسم 1 (الخلفية + النوم العميق + قفل Recents).")
                    Text("• لا التقاط من Chrome: الشهادة غير مثبتة، أو VPN متوقف، أو Chrome لم يُغلق ويُفتح من جديد.")
                    Text("• «تعذر بدء الوكيل»: المنفذ 8888 مشغول؛ غيّره من شاشة VPN إلى 8889 ثم أعد التشغيل.")
                    Text("• التحذير يستمر: شهادة قديمة أو وقت غير تلقائي؛ احذف وأعد التثبيت ثم أعد تشغيل الهاتف.")
                    Text("• الإشعار يختفي: اسمح بالإشعارات + أوقف تحسين البطارية (القسم 1).")
                    Text("• البوابة تفتح داخل تطبيق آخر: انسخ الرابط وافتحه في Chrome، فالالتقاط لا يرى WebView التطبيقات.")
                    Text("• الجلسة بلا mdk: سجّل الدخول حتى نهاية التحميل، وليس فقط فتح صفحة الدخول.")
                    Text("• هاتف ساخن أو بطارية تنقص بسرعة: طبيعي أثناء الوكيل؛ أوقف الالتقاط بعد الانتهاء.")
                }
            }

            SectionCard(title = "9. قائمة تحقق نهائية") {
                Text("☐ شهادة CA مثبتة كـ «شهادة المستخدم» وليست قديمة.")
                Text("☐ Hacker Z24 مسموح له بالعمل في الخلفية ومستثنى من تحسين البطارية.")
                Text("☐ التطبيق مقفول في شاشة التطبيقات الحديثة (علامة القفل).")
                Text("☐ Chrome مغلق تمامًا قبل تشغيل VPN.")
                Text("☐ VPN يعمل وشارة المفتاح ظاهرة في شريط الحالة.")
                Text("☐ تسجيل الدخول تم في Chrome نفسه وليس WebView تطبيق آخر.")
                Text("☐ الجلسة تحتوي mdk + كوكيز + User-Agent.")
                Text("☐ توجد نسخة مشفّرة من الجلسة، ولا توجد نسخة خام متروكة.")
                Text("☐ قفل التطبيق مضبوط على المهلة التي تناسبك.")
            }

            Callout(
                "كل شيء محلي: لا سيرفر خارجي ولا رفع للجلسات. استخدم التطبيق على جهازك وحسابك وبإذن صريح فقط.",
                title = "تذكير",
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
