# ملاحظاتي (My Notes) — Native Android App

تطبيق ملاحظات **أندرويد أصلي بالكامل** مبني باستخدام **Kotlin** و**Jetpack Compose** و**Material 3** (دون أي WebView أو HTML أو JavaScript)، مع دعم كامل للغة العربية واتجاه **RTL**.

## المميزات الرئيسية

- **إدارة الملاحظات الكاملة**: إنشاء، تعديل، حذف، أرشفة، سلة محذوفات (مع تفريغ تلقائي بعد 7 أيام عبر `WorkManager`)، وتثبيت الملاحظات.
- **قوائم المهام**: مربعات اختيار مع نقل المهام المكتملة للأسفل، إعادة الترتيب، ومسح المهام المكتملة.
- **صور داخل الملاحظة**: إضافة صور من المعرض، تغيير الحجم (100% / 60% / 35%)، نقل الصورة داخل النص، حذف، وعرض بملء الشاشة مع التكبير بالإصبعين.
- **التسجيل الصوتي**: تسجيل صوتي أصلي باستخدام `MediaRecorder` مع إيقاف مؤقت واستكمال، موجة صوتية حية، أكثر من تسجيل في الملاحظة الواحدة، تشغيل مع شريط موجة تفاعلي، إعادة تسمية، وحذف.
- **تخصيص المظهر**: الوضع الداكن (رمادي غامق / أسود AMOLED)، الفاتح (ورقي دافئ / أبيض ناصع)، 8 ألوان للملاحظات، 13 خلفية للمحرر، تحكم في حجم الخط مع معاينة مباشرة، عرض شبكة أو قائمة.
- **الأمان والخصوصية**: يعمل بالكامل دون إنترنت (Room Database + DataStore)، قفل برمز سري من 4 أرقام مشفّر بـ `SHA-256`.
- **تذكيرات وإشعارات**: جدولة تذكيرات للملاحظات مع إعادة جدولتها تلقائيًا بعد إعادة تشغيل الهاتف.
- **نسخ احتياطي واستعادة**: تصدير واستيراد بصيغة JSON متوافقة مع النسخ القديمة من ملف HTML والنسخ الجديدة التي تتضمن التسجيلات والتذكيرات.
- **نظام تحديث مستقل داخل التطبيق**: يفحص `version.json` وGitHub Releases، يعرض التغييرات والحجم، ينزّل APK بشريط تقدم حقيقي مع النسبة المئوية، يتحقق من سلامة الملف عبر `SHA-256`، ثم يطلق مثبت Android الرسمي.

## الهيكل البرمجي (MVVM)

```
app/src/main/java/com/mynotes/app/
├── MyNotesApplication.kt       # تهيئة Room وDataStore وWorkManager
├── MainActivity.kt             # التنقل السلس بين الشاشات وبوابة القفل
├── audio/VoiceAudioManager.kt  # التسجيل والتشغيل الصوتي الأصلي
├── data/
│   ├── backup/BackupManager.kt # استيراد وتصدير JSON (v1 & v2)
│   ├── db/                     # Room Entities, DAOs, AppDatabase, Mapper
│   ├── model/                  # Domain models & NoteUtils
│   ├── prefs/                  # DataStore SettingsRepository & PinHasher
│   └── repository/             # NotesRepository
├── reminder/ReminderScheduler.kt # AlarmManager + BroadcastReceivers
├── updater/AppUpdater.kt       # تحديث GitHub Releases + التحقق + المثبت
├── worker/TrashCleanupWorker.kt # حذف المحذوفات الأقدم من 7 أيام
└── ui/
    ├── MainViewModel.kt
    ├── components/             # AmbientBackground, VoiceRecorder, LockScreen, Dialogs
    ├── screens/                # HomeScreen, EditorScreen, SettingsScreen
    └── theme/                  # Colors, Theme, AppStrings (AR/EN)
```

## البناء والتوقيع الثابت

لضمان قبول Android للتحديث فوق النسخة المثبتة، استخدم نفس اسم الحزمة (`com.mynotes.app`) ونفس ملف التوقيع (`keystore.properties`):

```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

## نشر تحديث جديد مستقبلًا

1. ارفع `versionCode` و`versionName` في `app/build.gradle.kts`.
2. ابنِ APK موقّع بنفس الـ Keystore.
3. احسب `sha256sum` لملف APK وحدّث ملف `version.json` في المستودع.
4. أنشئ إصدارًا جديدًا على **GitHub Releases** وارفع ملف APK إليه.
5. سيظهر التحديث تلقائيًا لجميع المستخدمين من داخل قسم **تحديث التطبيق** في الإعدادات.
