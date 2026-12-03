# Hacker Z24

> نسخة جديدة نظيفة بالكامل (ليست تعديلًا على الكود القديم).
> Jetpack Compose + Material 3 + MVVM + تخزين مشفّر + VPN محلي + وكيل HTTPS محلي.

**الهدف:** دراسة ربط الجهاز (device binding) على بوابة الطالب `https://student.metmans.edu.eg`
على **حسابك الشخصي وجهازك وبإذن صريح فقط**. لا يوجد سيرفر خارجي، ولا رفع لأي بيانات.

---

## ما الجديد في 1.0.0 (الإصدار الأول)

- **إصلاح شريط الواجهة:** لم يعد شريط العنوان/التبويبات يرسم فوق شريط إشعارات الهاتف أو الكاميرا الأمامية (معالجة صحيحة لـ Android 15 والحواف/النتوءات).
- **التقاط تلقائي بدون ضغط أي زر** + علامة ✅ متحركة تظهر فور سحب الجلسة مع نص يوضح ما تم سحبه (`mdk` / `device_id` / كوكيز).
- **زر رجوع آمن:** أول ضغطة لا تخرج من التطبيق؛ يرجع للشاشة السابقة أو لصفحة المتصفح، ثم ضغطة ثانية للخروج.
- **صفحات تفاصيل لكل قيمة ولكل كوكي** مع حقل إدخال اختياري لكل عنصر (يُحفظ مشفرًا منفصلًا عن القيمة الأصلية ولا يعدّلها).
- **استقبال الملفات:** فتح أو مشاركة ملفات القيم/الكوكيز (JSON، `Set-Cookie`، `cookies.txt`، `name=value`) مباشرة من تطبيقات أخرى أو من مدير الملفات.
- **وضعان للواجهة:** المظهر العادي لـ Hacker Z24 هو الافتراضي، ومظهر Chrome الاختياري يشبه واجهة موجه Chrome (شريط كبسولة، قفل، تبويبات، قائمة إجراءات سفلية، صفحة تبويب جديدة، إمكانية نقل الشريط للأسفل وألوان Material You).
- **تقوية الإصدار الأول:** R8 كامل، توقيع releases عبر keystore خاص بك، تحقق من بصمة التوقيع، `FLAG_SECURE` اختياري لمنع لقطات الشاشة، وتحذيرات سلامة بسيطة (توقيع/جذر/مصحّح).
- **ما زال محفوظًا من 1.2.0:** لا فتح تلقائي لـ Chrome، شهادة قابلة للتثبيت/الحفظ/المشاركة/نسخ PEM، صلاحية 365 يومًا، قائمة جانبية، سجل انهيارات، ووكيل أكثر متانة.

### ملاحظة صادقة حول Play Protect

لا يمكن إزالة تحذير «تطبيق ضار / تثبيت على أي حال» من الكود وحده. Play Protect يقرر بناءً على التوقيع، السمعة، عدد المثبتين، والسلوك. التقليل يحدث عبر: توقيع Release ب keystore ثابت، R8، إزالة أي أذونات غير مستخدمة، والتوزيع عبر Play Console. إذا بقي التحذير على جهازك الشخصي فالخيار العملي هو «تثبيت على أي حال» أو إضافة التطبيق للاستثناءات. لا أعدك باختفائه تمامًا.

---


- **متصفح داخلي WebView** يلتقط تلقائيًا:
  - `mdk` / `device_key` / `met_device_key`
  - `device_id`
  - الكوكيز و`Set-Cookie`
  - `User-Agent` و`device_type` و`os_version`
  - `num_id` / `password` إن وُجدا (اختياري)
  - يحقن الجلسة لاحقًا (كوكيز + UA + تعبئة النموذج دون إرسال).
- **VPN محلي + وكيل HTTPS محلي** على `127.0.0.1:8888` لالتقاط حركة **Chrome** الخارجي.
  - شهادة CA تُنشأ داخل التطبيق وتُحفظ مشفّرة (AES-GCM + Android Keystore).
  - تثبيت الشهادة من داخل التطبيق عبر `KeyChain`.
  - حفظ الشهادة في `Download/` أو مشاركتها أو نسخ PEM.
- **قائمة جانبية (Drawer)** بكل الشاشات: المتصفح، الجلسات، VPN، الشهادة، الدليل، الإعدادات، السجل، حول.
- **وضعان للواجهة:** العادي هو الافتراضي؛ مظهر Chrome (ألوان + UA مطابق + شريط كبسولة وقفل وتقدم وعدّاد تبويبات وقائمة ⋮) يُفعّل من الإعدادات، مع خيار نقل الشريط للأسفل.
- **Camera** على مستوى التطبيق وداخل WebView (`getUserMedia`).
- **تخزين محلي مشفّر** للجلسات، بدون نسخ احتياطي سحابي.
- **لا قراءة للحافظة ولا لصق ذكي ولا مراقبة clipboard** إطلاقًا.

---

## البناء على Kali Linux

المتطلبات:

- JDK **17** (Temurin مثبت على `/opt/jdk-17` حسب إعدادك).
- Android SDK فيه:
  - `platforms;android-35`
  - `build-tools;35.0.0`
  - `platform-tools`

### الطريقة السريعة (سكربت جاهز)

```bash
git clone https://github.com/SEIbrahimSobhi/HackerZ24Fresh.git
cd HackerZ24Fresh

export JAVA_HOME=/opt/jdk-17
export ANDROID_HOME=/home/kali/android-sdk
./scripts/build-debug.sh
```

ثم:

```bash
export PATH="$ANDROID_HOME/platform-tools:$PATH"
./scripts/install-debug.sh
```

### الطريقة اليدوية

```bash
# 1) استنساخ المشروع
git clone https://github.com/SEIbrahimSobhi/HackerZ24Fresh.git
cd HackerZ24Fresh

# 2) مسار SDK
cp local.properties.example local.properties
# إذا كان SDK في مكان آخر:
# sed -i 's#^sdk.dir=.*#sdk.dir=/home/kali/android-sdk#' local.properties

# 3) البناء
export JAVA_HOME=/opt/jdk-17
export ANDROID_HOME=/home/kali/android-sdk
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"

./gradlew clean testDebugUnitTest assembleDebug --no-daemon
```

ملف APK:

```text
app/build/outputs/apk/debug/app-debug.apk
```

تثبيت:

```bash
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

> إذا كان الإصدار القديم المكسور مثبتًا على الهاتف، احذفه أولًا لتجنب بقاء بياناته القديمة:
> `adb uninstall com.example.hackerz24`

> إن ظهر أن `platforms;android-35` غير مثبت:
> `sdkmanager "platforms;android-35" "build-tools;35.0.0"`

### بناء Release موقّع (موصى به للتثبيت النهائي)

أنشئ keystore مرة واحدة على جهازك (**لا ترفعه إلى GitHub أبدًا**):

```bash
keytool -genkeypair -v -keystore ~/hackerz24-release.jks \
  -alias hackerz24 -keyalg RSA -keysize 2048 -validity 10000
```

ثم احسب بصمة SHA-256 للتوقيع ومررها للبناء حتى يعمل التحقق داخل التطبيق:

```bash
keytool -list -v -keystore ~/hackerz24-release.jks -alias hackerz24 \
  | grep -i 'SHA256:' | awk '{print $2}' | tr -d ':'
```

```bash
export JAVA_HOME=/opt/jdk-17
export ANDROID_HOME=/home/kali/android-sdk
export HZ24_KEYSTORE="$HOME/hackerz24-release.jks"
export HZ24_STORE_PASSWORD='كلمة-مرور-المتجر'
export HZ24_KEY_ALIAS='hackerz24'
export HZ24_SIGNATURE_SHA256='البصمة-الناتجة-من-الخطوة-السابقة'

./gradlew assembleRelease --no-daemon
# APK: app/build/outputs/apk/release/app-release.apk
adb install -r app/build/outputs/apk/release/app-release.apk
```

> إن لم تضبط متغيرات keystore فسيُبنى Release بتوقيع التصحيح؛ هذا يعمل للتجربة فقط،
> لكنه لا يقلل تحذير Play Protect. احتفظ بالـ keystore وكلمة المرور في مكان آمن.

---

## التشغيل لأول مرة (مختصر)

1. افتح التطبيق وامنح الكاميرا والإشعارات عند الطلب.
2. من القائمة الجانبية ← **الشهادة** ← **تثبيت الشهادة في النظام** ← `CA certificate` ← موافق.
3. من **VPN والالتقاط** ← **تشغيل VPN** ← وافق على نافذة النظام.
4. اضغط **فتح Chrome** وسجّل الدخول للبوابة بشكل طبيعي.
5. ارجع للتطبيق ← **الجلسات**؛ يجب أن تظهر `mdk`/`device_id` والكوكيز تلقائيًا.

> لا يفتح التطبيق Chrome تلقائيًا بعد تشغيل VPN. هذا مقصود لمنع القفزات والأعطال.

الدليل الكامل داخل التطبيق: القائمة الجانبية ← **الدليل**.

---

## كيف يعمل التقاط Chrome؟

```text
Chrome  ──HTTP CONNECT──▶  127.0.0.1:8888  ──TLS──▶  student.metmans.edu.eg
                              │
                              └─ شهادة موقعة من Hacker Z24 Local CA
                                 (مثبتة كـ CA مستخدم على الجهاز)

VPNService (Android 10+)
  addAllowedApplication("com.android.chrome")
  setHttpProxy(127.0.0.1:8888)
```

- الوكيل يعترض **المضيف المستهدف فقط**؛ أي اتصال آخر يمر نفقًا خامًا دون فحص.
- الطلبات `POST`، وأي طلب فيه `mdk`/`device_id`، وكوكيز الاستجابة تُلتقط تلقائيًا.
- الشهادة الخاصة لا تغادر مجلد التطبيق الخاص.

---

## البنية

```text
app/src/main/java/com/example/hackerz24/
├── app/                 Application
├── capture/             CaptureParser + WebViewCapture + JS bridge
├── core/                CaptureState, LogBus, FileExporter, ImportParser, AppIntegrity
├── data/                AppPrefs, KeystoreCrypto, SessionRepository
├── model/               CapturedSession, SessionJson, Annotation
├── session/             SessionApplier, CredentialInjector
├── ui/
│   ├── MainActivity.kt  AppRoot + Drawer + Launchers
│   ├── HackerZ24ViewModel.kt
│   ├── browser/         BrowserController, ChromeWebView, BrowserScreen
│   ├── screens/         Sessions, SessionDetail, VPN, Certificate, Guide, Settings, Logs, About
│   ├── components/      Common widgets + DrawerContent + CaptureBadge
│   └── theme/           Hacker dark + Chrome light/dark
└── vpn/                 LocalCa, MitmProxy, CaptureVpnService, controllers
```

---

## الخصوصية والأمان

- لا اتصال بأي خادم تابع للتطبيق.
- الوكيل يستمع على `127.0.0.1` فقط.
- الجلسات في `sessions.enc` بتشفير AES-256-GCM، المفتاح في Android Keystore.
- المفتاح الخاص للـ CA في `ca.key.enc` بنفس الطريقة.
- `allowBackup=false` و`dataExtractionRules` تمنع النسخ السحابي.
- لا توجد صلاحية `QUERY_ALL_PACKAGES` ولا قراءة حافظة.
- إدخالاتك الاختيارية لكل قيمة/كوكي تُحفظ في `annotations.enc` بنفس التشفير، منفصلة عن القيمة الأصلية.
- `FLAG_SECURE` (قابل للإيقاف من الإعدادات) يمنع لقطات الشاشة عند عرض القيم.
- تحقق بصمة التوقيع + R8 full mode في إصدار Release. هذه طبقة ردع، ليست ضمانًا أمنيًا مطلقًا.

**لا تستخدم التطبيق على اتصالات أو حسابات لا تملك إذنًا صريحًا باختبارها.**

---

## استكشاف الأخطاء

| المشكلة | الحل |
|---|---|
| Chrome يعرض تحذير شهادة | الشهادة غير مثبتة/قديمة. ثبّت النسخة الحالية من شاشة الشهادة ثم أغلق Chrome تمامًا وافتحه. |
| لا يظهر التقاط من Chrome | تأكد أن VPN يعمل، وأن الشهادة مثبتة كـ CA مستخدم، وأنك تستخدم Chrome نفسه. |
| «تعذر بدء الوكيل» | غيّر المنفذ من شاشة VPN (مثلاً 8889) ثم أعد التشغيل. |
| VPN ينقطع عند قفل الشاشة | إعدادات البطارية ← Hacker Z24 ← السماح بالعمل في الخلفية (ColorOS). |
| التطبيق يغلق | افتح **السجل** وانسخ آخر الأسطر. أصبح التطبيق يحفظ آخر انهيار في `last-crash.txt` ويعرضه في السجل عند التشغيل التالي. |
| الجلسة ناقصة | سجّل الدخول من المتصفح الداخلي مرة، أو أعد تحميل صفحة البوابة في Chrome. |
| Play Protect يقول «تطبيق ضار» | استخدم Release الموقّع ب keystore ثابت. إن بقي التحذير فاختر «تثبيت على أي حال» أو أضف استثناءً؛ لا يمكن ضمان الاختفاء من الكود. |
| شريط العنوان تحت شريط الإشعارات | أعد تثبيت الإصدار 1.0.0؛ تمت معالجة insets وAndroid 15. |
| ضغطة رجوع أغلقت التطبيق | تأكد أنك تستخدم 1.0.0؛ أول ضغطة ترجع للشاشة السابقة والثانية فقط تخرج. |

---

## ملاحظات فنية مهمة

- `compileSdk`/`targetSdk` = **35**، `minSdk` = **26**.
- **تم التحقق من البناء الكامل في بيئة التطوير:** `:app:assembleDebug` نجح وأنتج `app-debug.apk` (حوالي 21 MB) مع Kotlin 2.0.0 وAGP 8.5.2 وGradle 8.9.
- أيقونة التطبيق مُولَّدة من `icon_source.jpg` بمقاس مربع مع الحفاظ على النسبة (بدون تمطيط)، وتشمل أيقونة تكيفية ونسخ mipmap لكل الكثافات.
- `VpnService.Builder.setHttpProxy` متاح من Android 10. على Android 9 وأقدم استخدم «الوكيل فقط» + Proxy يدوي للواي فاي.
- وكيل TLS مكتوب بـ Kotlin/BouncyCastle، بلا مكتبات native.
- التقاط Chrome يحتاج أن يمر الطلب عبر الوكيل؛ صفحات تستخدم WebSocket/Service Worker قد تحتاج إعادة تحميل.
- الوكيل يعيد استخدام نفس نفق TLS لعدة طلبات، فلا يُنشئ اتصالًا جديدًا لكل صورة/ملف.
- **لم يُختبر التشغيل الفعلي على Oppo A78 في بيئة البناء الحالية** (لا يوجد جهاز/محاكي). إذا ظهر خطأ، افتح «السجل» وانسخ آخر الأسطر أو ناتج Gradle.

---

## الترخيص

للاستخدام الشخصي/التعليمي على حسابك وبإذن. راجع قوانين بلدك وسياسة المؤسسة.
