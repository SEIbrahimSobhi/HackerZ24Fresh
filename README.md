# Hacker Z24

> نسخة جديدة نظيفة بالكامل (ليست تعديلًا على الكود القديم).
> Jetpack Compose + Material 3 + MVVM + تخزين مشفّر + VPN محلي + وكيل HTTPS محلي.

**الهدف:** دراسة ربط الجهاز (device binding) على بوابة الطالب `https://student.metmans.edu.eg`
على **حسابك الشخصي وجهازك وبإذن صريح فقط**. لا يوجد سيرفر خارجي، ولا رفع لأي بيانات.

---

## ما الجديد في 1.2.0 (إصلاح المشاكل التي ذكرتها)

- التطبيق لم يعد يفتح Chrome تلقائيًا بعد تشغيل VPN؛ الزر يبقى معطّلًا حتى يعمل الالتقاط فعلًا.
- الشهادة تُنشأ مرة واحدة وتُحفظ، وتظهر بياناتها، ويمكن **تثبيتها/حفظها في Downloads/مشاركتها/نسخ PEM** من شاشة الشهادة.
- شهادة الخادم الداخلية صالحة 365 يومًا فقط حتى لا يرفضها Chrome.
- واجهة Chrome أصبحت الوضع الافتراضي (ألوان Chrome + UA + شريط عنوان/قفل/تقدم/تبويب/⋮/شريط سفلي)، ويمكن إيقافها من الإعدادات.
- قائمة جانبية كاملة بكل المزايا.
- حماية من الانهيار: تسجيل آخر انهيار وعرضه في السجل، وعدم إسقاط التطبيق عند فشل التخزين أو خدمة الخلفية.
- إصلاح معالجة استجابات `HEAD` و`204/304` و`Connection: close` في الوكيل.
- التقاط قيم الربط أيضًا من هيدرات الطلب ومن النطاق `metmans.edu.eg` كاملًا.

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
- **واجهة Chrome** مفعّلة افتراضيًا (ألوان Chrome + UA مطابق + شريط عنوان وقفل وتقدم وعدّاد تبويبات وقائمة ⋮ وشريط سفلي)، ويمكن إيقافها من الإعدادات.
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
├── core/                CaptureState, LogBus, FileExporter
├── data/                AppPrefs, KeystoreCrypto, SessionRepository
├── model/               CapturedSession, SessionJson
├── session/             SessionApplier, CredentialInjector
├── ui/
│   ├── MainActivity.kt  AppRoot + Drawer + Launchers
│   ├── HackerZ24ViewModel.kt
│   ├── browser/         BrowserController, ChromeWebView, BrowserScreen
│   ├── screens/         Sessions, VPN, Certificate, Guide, Settings, Logs, About
│   ├── components/      Common widgets + DrawerContent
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
