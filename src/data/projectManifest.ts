export interface ProjectFileEntry {
  path: string;
  layer: 'Gradle' | 'الموارد' | 'قاعدة البيانات' | 'المحركات' | 'الشبكة المحلية' | 'واجهات Compose' | 'الاختبارات' | 'GitHub Actions';
  summaryAr: string;
}

export const ANDROID_PROJECT_FILES: ProjectFileEntry[] = [
  { path: '.github/workflows/build-apk.yml', layer: 'GitHub Actions', summaryAr: 'تشغيل Ubuntu + JDK 17 + Android SDK + اختبارات الوحدة وبناء ورفع Fakkir-Android.apk' },
  { path: 'README.md', layer: 'GitHub Actions', summaryAr: 'دليل عربي شامل للتنزيل من الهاتف وتوسيع بنك الأسئلة وربط Hotspot' },
  { path: 'android/settings.gradle.kts', layer: 'Gradle', summaryAr: 'إعداد مستودعات وموديول مشروع Android الأصلي' },
  { path: 'android/build.gradle.kts', layer: 'Gradle', summaryAr: 'تعريف إضافات AGP وKotlin وCompose وKSP وSerialization' },
  { path: 'android/gradle/libs.versions.toml', layer: 'Gradle', summaryAr: 'كتالوج الإصدارات المستقرة والمتوافقة لجميع المكتبات' },
  { path: 'android/app/build.gradle.kts', layer: 'Gradle', summaryAr: 'إعدادات البناء والـ minSdk 26 / targetSdk 35 وتوقيع Release الآمن عبر Secrets' },
  { path: 'android/app/src/main/AndroidManifest.xml', layer: 'الموارد', summaryAr: 'تفعيل RTL وصلاحيات LAN/Hotspot المحلية والاهتزاز فقط' },
  { path: 'android/app/src/main/assets/questions_seed.json', layer: 'الموارد', summaryAr: 'بنك أسئلة عربي موثّق خالٍ من التكرار يغطي الأقسام الـ 19 والأنماط الـ 15' },
  { path: 'android/app/src/main/res/drawable-nodpi/ic_fakkir_emblem.jpg', layer: 'الموارد', summaryAr: 'شعار فَكِّر الفني (الدماغ والمصباح داخل إطار هندسي)' },
  { path: 'android/app/src/main/res/drawable-nodpi/bg_fakkir_adventure.jpg', layer: 'الموارد', summaryAr: 'خلفية خريطة المغامرات 2.5D' },
  { path: 'android/app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml', layer: 'الموارد', summaryAr: 'أيقونة تطبيق Android التكيفية (Adaptive Icon)' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/data/model/GameModels.kt', layer: 'قاعدة البيانات', summaryAr: 'نماذج الأقسام الـ 19 والأنماط الـ 15 والبيئات الـ 8 والمساعدات والشخصيات' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/data/db/Entities.kt', layer: 'قاعدة البيانات', summaryAr: 'جداول Room للأسئلة والمراحل والملف والإنجازات ومنع التكرار والسجل' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/data/db/Daos.kt', layer: 'قاعدة البيانات', summaryAr: 'استعلامات Room التفاعلية بـ Flow' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/data/db/FakkirDatabase.kt', layer: 'قاعدة البيانات', summaryAr: 'قاعدة البيانات المحلية fakkir_local.db دون أي سحابة' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/data/prefs/SettingsDataStore.kt', layer: 'قاعدة البيانات', summaryAr: 'حفظ إعدادات الصوت والوقت والاهتزاز وتخفيف الحركة محلياً' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/data/repository/QuestionRepository.kt', layer: 'قاعدة البيانات', summaryAr: 'تحميل البنك الأساسي والاستيراد الآمن لحزم JSON دون إنترنت' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/data/repository/GameRepository.kt', layer: 'قاعدة البيانات', summaryAr: 'حفظ النجوم والعملات والخبرة والمستويات والإنجازات والشخصيات' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/domain/StageEngine.kt', layer: 'المحركات', summaryAr: 'توليد ديناميكي لـ 1000 مرحلة قابلة للتوسع إلى 5000+ مع 8 عوالم ومحطات كل 50/100' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/domain/QuestionEngine.kt', layer: 'المحركات', summaryAr: 'خلط الأقسام داخل المرحلة ومنع التكرار وتطبيع النص العربي والتحقق من المساعدات' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/domain/AiOpponentEngine.kt', layer: 'المحركات', summaryAr: 'خصم كمبيوتر بـ 4 مستويات مستقلة ودقة وسرعة تفكير واقعية' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/domain/JsonQuestionValidator.kt', layer: 'المحركات', summaryAr: 'التحقق الصارم من حزم الأسئلة المستوردة ومنع التكرار والحقن' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/domain/GameAudioManager.kt', layer: 'المحركات', summaryAr: 'مؤثرات صوتية واهتزاز محلي يحترم إعدادات اللاعب' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/multiplayer/LanProtocol.kt', layer: 'الشبكة المحلية', summaryAr: 'بروتوكول JSON متزامن، لا يكشف الإجابة الصحيحة، ويمنع احتساب النقاط المكرر' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/multiplayer/LanDiscoveryManager.kt', layer: 'الشبكة المحلية', summaryAr: 'اكتشاف المضيف عبر NSD/mDNS وUDP Broadcast وقراءة عنوان IP المحلي' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/multiplayer/TcpMultiplayerTransport.kt', layer: 'الشبكة المحلية', summaryAr: 'اتصال TCP محلي مباشر مع مهلة إعادة اتصال 20 ثانية' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/ui/components/FakkirBrand.kt', layer: 'واجهات Compose', summaryAr: 'شعار فَكِّر Vector وبوصلة المعرفة الأسطرلابية المتحركة (بديلاً عن الروبوت)' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/ui/components/QuestionImageCard.kt', layer: 'واجهات Compose', summaryAr: 'عرض الصور والمعالم المحلية مع ربط R.drawable آمن وميزة التكبير بملء الشاشة' },
  { path: 'android/app/src/main/res/drawable-nodpi/img_landmark_tower.jpg', layer: 'الموارد', summaryAr: 'صورة برج بيزا المائل المدمجة دون إنترنت (Q0037)' },
  { path: 'android/app/src/main/res/drawable-nodpi/img_landmark_big_ben.jpg', layer: 'الموارد', summaryAr: 'صورة ساعة بيغ بن المدمجة دون إنترنت (Q0030)' },
  { path: 'android/app/src/main/res/drawable-nodpi/img_landmark_petra.jpg', layer: 'الموارد', summaryAr: 'صورة خزنة البتراء الوردية المدمجة دون إنترنت (Q0035)' },
  { path: 'android/app/src/main/res/drawable-nodpi/img_landmark_everest.jpg', layer: 'الموارد', summaryAr: 'صورة قمة إيفرست المدمجة دون إنترنت (Q0067)' },
  { path: 'android/app/src/main/res/drawable-nodpi/img_animal_cheetah.jpg', layer: 'الموارد', summaryAr: 'صورة الفهد الصياد المدمجة دون إنترنت (Q0061)' },
  { path: 'android/app/src/main/res/drawable-nodpi/img_animal_blue_whale.jpg', layer: 'الموارد', summaryAr: 'صورة الحوت الأزرق المدمجة دون إنترنت (Q0062)' },
  { path: 'android/app/src/main/res/drawable/img_science_heart.xml', layer: 'الموارد', summaryAr: 'رسم Vector عالي الدقة للقلب البشري ونبض ECG (Q0044)' },
  { path: 'android/app/src/main/res/drawable/img_animal_camel.xml', layer: 'الموارد', summaryAr: 'رسم Vector عالي الدقة لسفينة الصحراء الجمل (Q0064)' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/ui/screens/HomeScreen.kt', layer: 'واجهات Compose', summaryAr: 'الشاشة الرئيسية الكاملة مع المستوى والعملات والنجوم والأطوار' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/ui/screens/AdventureMapScreen.kt', layer: 'واجهات Compose', summaryAr: 'خريطة المراحل 2.5D بمؤشر بوصلة المعرفة وموجات التحديد الذهبية المتوسعة' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/ui/screens/QuizScreen.kt', layer: 'واجهات Compose', summaryAr: 'واجهة اللعب المتكيفة لجميع الأنماط الـ 15 والمساعدات والشرح والصور الكاملة' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/ui/screens/AiSelectScreen.kt', layer: 'واجهات Compose', summaryAr: 'شاشة اختيار مستوى الكمبيوتر (مبتدئ، متوسط، محترف، أسطوري)' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/ui/screens/MultiplayerScreen.kt', layer: 'واجهات Compose', summaryAr: 'ردهة ومباريات Hotspot بالمواجهة المباشرة والتناوب مع عرض الصور البصرية' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/ui/screens/SecondaryScreens.kt', layer: 'واجهات Compose', summaryAr: 'المكافآت والإنجازات والملف واستيراد JSON والإعدادات وعن اللعبة' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/ui/navigation/FakkirNavHost.kt', layer: 'واجهات Compose', summaryAr: 'شجرة التنقل الكاملة مع انتقالات RTL سلسة تحترم إعداد تقليل الحركة' },
  { path: 'android/app/src/main/java/com/alsabyani/fakkir/ui/viewmodel/MainViewModel.kt', layer: 'واجهات Compose', summaryAr: 'منطق الحالة والربط بين الواجهات وقاعدة البيانات والشبكة' },
  { path: 'android/app/src/test/java/com/alsabyani/fakkir/StageEngineTest.kt', layer: 'الاختبارات', summaryAr: 'اختبارات المراحل الـ 1000–5000 والصعوبة والنجوم والمحطات' },
  { path: 'android/app/src/test/java/com/alsabyani/fakkir/QuestionEngineTest.kt', layer: 'الاختبارات', summaryAr: 'اختبارات خلط الأقسام والتطبيع العربي والمساعدات واستيراد JSON' },
  { path: 'android/app/src/test/java/com/alsabyani/fakkir/AiAndMultiplayerTest.kt', layer: 'الاختبارات', summaryAr: 'اختبارات واقعية الذكاء الاصطناعي وبروتوكول الشبكة ومنع التكرار' },
  { path: 'android/app/src/test/java/com/alsabyani/fakkir/QuestionImageCoverageTest.kt', layer: 'الاختبارات', summaryAr: 'اختبار يتحقق من وجود ملف صورة حقيقي لكل سؤال بصري داخل المشروع' }
];

export const STAGE_BIOMES = [
  { name: 'الغابات', range: '1 – 125', difficulty: 'سهلة / متوسطة', color: '#34D399' },
  { name: 'الجبال', range: '126 – 250', difficulty: 'متوسطة', color: '#60A5FA' },
  { name: 'القلاع', range: '251 – 375', difficulty: 'متوسطة / صعبة', color: '#D4AF37' },
  { name: 'الصحراء', range: '376 – 500', difficulty: 'صعبة', color: '#F59E0B' },
  { name: 'الجزر', range: '501 – 625', difficulty: 'صعبة / محترفة', color: '#38BDF8' },
  { name: 'المدن الخيالية', range: '626 – 750', difficulty: 'محترفة', color: '#E879F9' },
  { name: 'العوالم الفضائية', range: '751 – 875', difficulty: 'محترفة / أسطورية', color: '#818CF8' },
  { name: 'الممرات المضيئة', range: '876 – 1000', difficulty: 'أسطورية', color: '#FDE047' }
];

export const CATEGORY_LABELS_AR: Record<string, string> = {
  QURAN: 'القرآن الكريم',
  ISLAM: 'الدين الإسلامي',
  PROPHETS: 'الأنبياء',
  SEERAH: 'السيرة النبوية',
  SAHABA: 'الصحابة',
  GENERAL_CULTURE: 'الثقافة العامة',
  HISTORY: 'التاريخ',
  GEOGRAPHY: 'الجغرافيا',
  SCIENCE: 'العلوم',
  MATH: 'الرياضيات',
  FOOTBALL: 'كرة القدم',
  SPORTS: 'الرياضات المختلفة',
  ANIMALS: 'الحيوانات',
  NATURE: 'الطبيعة',
  TECHNOLOGY: 'التكنولوجيا',
  INVENTIONS: 'الاختراعات',
  ARABIC_LANGUAGE: 'اللغة العربية',
  RIDDLES: 'الألغاز والذكاء',
  MISCELLANEOUS: 'معلومات متنوعة'
};

export const TYPE_LABELS_AR: Record<string, string> = {
  MULTIPLE_CHOICE: 'اختيار من متعدد',
  TRUE_FALSE: 'صح أو خطأ',
  FILL_BLANK: 'أكمل العبارة',
  COMPLETE_AYAH: 'أكمل الآية',
  IMAGE_RECOGNITION: 'تعرف على الصورة',
  GUESS_CHARACTER: 'خمن الشخصية',
  GUESS_ANIMAL: 'خمن الحيوان',
  GUESS_PLACE: 'خمن المكان',
  RIDDLE: 'ألغاز ذهنية',
  FAST_MATH: 'حساب سريع',
  ORDER_EVENTS: 'ترتيب الأحداث',
  ORDER_WORDS: 'ترتيب الكلمات',
  SPOT_ERROR: 'اكتشف الخطأ',
  SPEED_QUESTION: 'سؤال سرعة',
  OPEN_ANSWER: 'إجابة دون خيارات'
};
