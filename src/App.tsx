import React, { useMemo, useState } from 'react';
import {
  BookOpen,
  Check,
  Code2,
  Download,
  ExternalLink,
  FolderGit2,
  Map,
  Search,
  ShieldCheck,
  Smartphone,
  Sparkles,
  Wifi
} from 'lucide-react';
import stages1000 from './data/stages_1000.json';
import {
  deduplicateQuestionBank,
  UnifiedQuestion
} from './lib/questionEngine';
import { PuzzleRunnerPanel } from './components/PuzzleRunnerPanel';
import {
  ANDROID_PROJECT_FILES,
  CATEGORY_LABELS_AR,
  ProjectFileEntry,
  STAGE_BIOMES,
  TYPE_LABELS_AR
} from './data/projectManifest';

type SeedQuestion = UnifiedQuestion;

const QUESTION_PHOTO_PATHS: Record<string, string> = {
  landmark_tower: '/src/assets/images/landmark_tower_1797804061048.jpg',
  landmark_big_ben: '/src/assets/images/landmark_big_ben_1797804062125.jpg',
  landmark_petra: '/src/assets/images/landmark_petra_1797804062099.jpg',
  landmark_everest: '/src/assets/images/landmark_everest_1797804064389.jpg',
  animal_cheetah: '/src/assets/images/animal_cheetah_1797804062838.jpg',
  animal_blue_whale: '/src/assets/images/animal_blue_whale_1797804062871.jpg'
};

const AVATARS_3D_PREVIEW = [
  { id: 'avatar_3d_explorer', title: 'المستكشف', note: 'روح المغامرة', src: '/src/assets/images/avatar_3d_explorer_1797804963779.jpg' },
  { id: 'avatar_3d_scholar', title: 'الباحثة', note: 'روح المعرفة', src: '/src/assets/images/avatar_3d_scholar_1797804963601.jpg' },
  { id: 'avatar_3d_thinker', title: 'المفكر الصغير', note: 'مناسب للأطفال', src: '/src/assets/images/avatar_3d_thinker_1797804965657.jpg' },
  { id: 'avatar_3d_strategist', title: 'الحكيم', note: 'هدوء وثقة', src: '/src/assets/images/avatar_3d_strategist_1797804965450.jpg' }
];

function QuestionVisual({ imageKey, alt }: { imageKey: string; alt: string }) {
  const photo = QUESTION_PHOTO_PATHS[imageKey];
  if (photo) {
    return (
      <div className="overflow-hidden rounded-lg border border-[#D4AF37]/30 bg-[#0B1026]">
        <img
          src={photo}
          alt={alt}
          referrerPolicy="no-referrer"
          className="h-44 w-full object-cover"
        />
      </div>
    );
  }
  if (imageKey === 'science_heart') {
    return (
      <div className="overflow-hidden rounded-lg border border-[#D4AF37]/30 bg-[#0E1730] flex items-center justify-center h-44">
        <svg viewBox="0 0 400 300" className="h-full w-full" aria-label={alt}>
          <rect width="400" height="300" fill="#0E1730" />
          <circle cx="200" cy="150" r="115" fill="none" stroke="#1E3A5F" strokeWidth="2" />
          <circle cx="200" cy="150" r="85" fill="none" stroke="#2563EB" strokeOpacity="0.4" strokeWidth="2" />
          <path d="M20,165 L95,165 L112,140 L128,192 L145,108 L165,205 L182,165 L220,165 L236,138 L254,190 L270,115 L288,165 L380,165" fill="none" stroke="#38BDF8" strokeWidth="3.5" strokeLinecap="round" strokeLinejoin="round" strokeOpacity="0.7" />
          <path d="M204,242 C204,242 124,190 124,124 C124,90 150,68 178,68 C195,68 202,78 204,88 C206,78 213,68 230,68 C258,68 284,90 284,124 C284,190 204,242 204,242 Z" fill="#7F1D1D" />
          <path d="M200,236 C200,236 120,184 120,118 C120,84 146,62 174,62 C191,62 198,72 200,82 C202,72 209,62 226,62 C254,62 280,84 280,118 C280,184 200,236 200,236 Z" fill="#DC2626" />
          <path d="M142,118 C142,96 156,82 174,80 C166,94 162,110 162,126 C162,146 170,166 184,186 C158,166 142,142 142,118 Z" fill="#F87171" fillOpacity="0.45" />
        </svg>
      </div>
    );
  }
  if (imageKey === 'animal_camel') {
    return (
      <div className="overflow-hidden rounded-lg border border-[#D4AF37]/30 bg-[#F59E0B] flex items-center justify-center h-44">
        <svg viewBox="0 0 400 300" className="h-full w-full" aria-label={alt}>
          <rect width="400" height="200" fill="#F59E0B" />
          <rect y="90" width="400" height="110" fill="#FBBF24" fillOpacity="0.6" />
          <circle cx="295" cy="95" r="48" fill="#FEF3C7" />
          <path d="M0,185 Q100,145 210,182 T400,175 L400,300 L0,300 Z" fill="#D97706" />
          <path d="M0,222 Q130,182 250,218 T400,208 L400,300 L0,300 Z" fill="#B45309" />
          <path d="M126,242 L134,185 C124,180 120,170 122,158 C126,144 140,140 154,136 C164,120 178,108 196,108 C216,108 228,124 238,136 C250,136 260,130 264,116 C268,102 272,88 286,86 L300,86 C306,86 308,92 304,96 L290,100 C286,118 280,142 266,158 C258,168 248,176 244,188 L250,242 L238,242 L230,194 C224,196 218,196 214,196 L210,242 L198,242 L200,194 C188,194 176,192 168,190 L162,242 L150,242 L156,194 C150,192 146,190 144,190 L138,242 Z" fill="#2D1608" />
        </svg>
      </div>
    );
  }
  return null;
}

const COMBINED_DEDUP = deduplicateQuestionBank(stages1000 as SeedQuestion[]);
const QUESTIONS = COMBINED_DEDUP.unique;
const REMOVED_DUPLICATES_COUNT = COMBINED_DEDUP.removedIds.length;

const DIFF_AR: Record<string, string> = {
  EASY: 'سهلة',
  MEDIUM: 'متوسطة',
  HARD: 'صعبة',
  EXPERT: 'محترفة',
  LEGENDARY: 'أسطورية'
};

type SectionTab = 'files' | 'questions' | 'play' | 'biomes' | 'hotspot';
type LayerFilter = 'الكل' | ProjectFileEntry['layer'];

export default function App() {
  const [activeTab, setActiveTab] = useState<SectionTab>('files');
  const [layerFilter, setLayerFilter] = useState<LayerFilter>('الكل');
  const [fileQuery, setFileQuery] = useState('');
  const [categoryFilter, setCategoryFilter] = useState<string>('ALL');
  const [questionTypeFilter, setQuestionTypeFilter] = useState<string>('ALL');
  const [questionQuery, setQuestionQuery] = useState('');
  const [revealedIds, setRevealedIds] = useState<Set<string>>(new Set());

  const stats = useMemo(() => {
    const categories = new Set(QUESTIONS.map((q) => q.category));
    const types = new Set(QUESTIONS.map((q) => q.type));
    return {
      totalQuestions: QUESTIONS.length,
      categoriesCount: categories.size,
      typesCount: types.size,
      filesCount: ANDROID_PROJECT_FILES.length
    };
  }, []);

  const filteredFiles = useMemo(() => {
    return ANDROID_PROJECT_FILES.filter((file) => {
      const matchLayer = layerFilter === 'الكل' || file.layer === layerFilter;
      const q = fileQuery.trim().toLowerCase();
      const matchQuery = !q || file.path.toLowerCase().includes(q) || file.summaryAr.includes(q);
      return matchLayer && matchQuery;
    });
  }, [layerFilter, fileQuery]);

  const filteredQuestions = useMemo(() => {
    return QUESTIONS.filter((q) => {
      const matchCat =
        categoryFilter === 'ALL' ||
        (categoryFilter === 'VISUAL_ONLY' ? Boolean(q.imageKey) : q.category === categoryFilter);
      const matchType = questionTypeFilter === 'ALL' || q.type === questionTypeFilter;
      const s = questionQuery.trim();
      const matchText = !s || q.text.includes(s) || q.correctAnswer.includes(s);
      return matchCat && matchType && matchText;
    });
  }, [categoryFilter, questionTypeFilter, questionQuery]);

  const toggleReveal = (id: string) => {
    setRevealedIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  const downloadSeedJson = () => {
    const blob = new Blob([JSON.stringify(QUESTIONS, null, 2)], { type: 'application/json;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = 'stages_1000.json';
    link.click();
    URL.revokeObjectURL(url);
  };

  const layers: LayerFilter[] = ['الكل', 'GitHub Actions', 'Gradle', 'قاعدة البيانات', 'المحركات', 'الشبكة المحلية', 'واجهات Compose', 'الموارد', 'الاختبارات'];

  return (
    <div dir="rtl" className="min-h-screen bg-[#0D1426] text-[#EDF1F7]">
      {/* Strict 3-Zone Top Bar */}
      <header className="sticky top-0 z-20 border-b border-[#CFAF5C]/15 bg-[#0D1426]/95 backdrop-blur-sm">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-8 px-6 py-4">
          <a href="#top" className="text-xl font-extrabold tracking-tight text-[#E6CC7E] whitespace-nowrap shrink-0">
            فَكِّر – FAKKIR
          </a>
          <nav className="hidden md:flex items-center gap-6 text-sm font-medium text-[#B3BDD8]">
            <a href="#explorer" onClick={() => setActiveTab('files')} className="hover:text-[#F4D35E] transition-colors whitespace-nowrap shrink-0">ملفات Android</a>
            <a href="#explorer" onClick={() => setActiveTab('questions')} className="hover:text-[#F4D35E] transition-colors whitespace-nowrap shrink-0">بنك الأسئلة</a>
            <a href="#explorer" onClick={() => setActiveTab('biomes')} className="hover:text-[#F4D35E] transition-colors whitespace-nowrap shrink-0">خريطة المراحل</a>
            <a href="#apk-guide" className="hover:text-[#F4D35E] transition-colors whitespace-nowrap shrink-0">بناء APK</a>
            <a href="#developer" className="hover:text-[#F4D35E] transition-colors whitespace-nowrap shrink-0">المطور</a>
          </nav>
          <a
            href="#apk-guide"
            className="px-4 py-2 text-xs font-bold text-[#0B1026] bg-[#D4AF37] rounded-lg hover:bg-[#F4D35E] transition-colors whitespace-nowrap shrink-0"
          >
            خطوات تنزيل APK
          </a>
        </div>
      </header>

      <main id="top" className="mx-auto max-w-6xl px-6 py-10 space-y-12">
        {/* Hero Split */}
        <section className="grid gap-8 lg:grid-cols-12 items-stretch">
          <div className="lg:col-span-7 flex flex-col justify-between gap-6">
            <div className="space-y-4">
              <div className="flex items-center gap-4">
                <img
                  src="/src/assets/images/fakkir_app_icon_1797783210182.jpg"
                  alt="أيقونة تطبيق فَكِّر Android"
                  referrerPolicy="no-referrer"
                  className="h-16 w-16 rounded-2xl border border-[#D4AF37]/40 object-cover shrink-0"
                />
                <div>
                  <p className="text-xs font-medium text-[#D4AF37]">
                    مشروع Android Native أصلي · Kotlin · Jetpack Compose · Material 3
                  </p>
                  <h1 className="text-3xl sm:text-4xl font-extrabold text-[#F4F6FC] leading-tight mt-1">
                    فَكِّر – FAKKIR
                  </h1>
                </div>
              </div>
              <p className="text-lg text-[#D4AF37] font-semibold">
                «ليست مجرد أسئلة... إنها معركة العقول!»
              </p>
              <p className="text-sm leading-relaxed text-[#B3BDD8] max-w-2xl">
                هذه الواجهة هي لوحة استعراض ومراجعة لمشروع <strong className="text-[#F1F3FA]">Android Native</strong> الحقيقي
                المحفوظ داخل مجلد <code className="font-mono text-[#F4D35E] px-1">android/</code>، وليست بديلاً عنه. نظراً لأن
                بيئة المعاينة السحابية هنا تعمل بنظام Node/Vite ولا تحتوي على Android SDK، تم تجهيز ملف{' '}
                <code className="font-mono text-[#F4D35E] px-1">.github/workflows/build-apk.yml</code> لبناء وتصدير ملف{' '}
                <strong className="text-[#F1F3FA]">Fakkir-Android.apk</strong> فعلياً بمجرد الربط مع GitHub.
              </p>
            </div>

            <div className="flex flex-wrap items-center gap-3">
              <a
                href="#apk-guide"
                className="inline-flex items-center gap-2 rounded-lg bg-[#D4AF37] px-5 py-2.5 text-sm font-bold text-[#0B1026] hover:bg-[#F4D35E] transition-colors whitespace-nowrap shrink-0"
              >
                <FolderGit2 className="h-4 w-4" />
                تشغيل GitHub Actions واستخراج APK
              </a>
              <button
                type="button"
                onClick={downloadSeedJson}
                className="inline-flex items-center gap-2 rounded-lg border border-[#D4AF37]/35 bg-[#141B3A] px-5 py-2.5 text-sm font-semibold text-[#F1F3FA] hover:border-[#D4AF37] transition-colors whitespace-nowrap shrink-0"
              >
                <Download className="h-4 w-4 text-[#D4AF37]" />
                تنزيل stages_1000.json (1,000 مرحلة)
              </button>
            </div>
          </div>

          <div className="lg:col-span-5 relative overflow-hidden rounded-2xl border border-[#D4AF37]/25 bg-[#141B3A]">
            <img
              src="/src/assets/images/fakkir_adventure_backdrop_1797783212273.jpg"
              alt="تصور خريطة مغامرات فَكِّر 2.5D"
              referrerPolicy="no-referrer"
              className="h-full min-h-[260px] w-full object-cover"
            />
            <div className="absolute inset-0 bg-gradient-to-t from-[#0B1026]/90 via-[#0B1026]/20 to-transparent flex flex-col justify-end p-5">
              <p className="text-sm font-bold text-[#F4D35E]">خريطة مغامرات 2.5D داخل التطبيق</p>
              <p className="text-xs text-[#D5DCF0] mt-1">1,000 مرحلة افتراضية · قابلة للتوسع إلى 5,000+ · 8 عوالم بيئية</p>
            </div>
          </div>
        </section>

        {/* Clean 4-Column Metrics Strip */}
        <section className="grid grid-cols-2 lg:grid-cols-4 border-y border-[#D4AF37]/15 divide-y lg:divide-y-0 lg:divide-x lg:divide-x-reverse divide-[#D4AF37]/15">
          <div className="py-5 px-4">
            <p className="text-xs text-[#B3BDD8]">الأسئلة الموثّقة فعلياً</p>
            <p className="text-2xl font-bold text-[#F4D35E] tabular-nums mt-1">{stats.totalQuestions}</p>
            <p className="text-xs text-[#8E9BBF] mt-1">فريدة دون تكرار · قابلة للاستيراد حتى 10,000+</p>
          </div>
          <div className="py-5 px-4">
            <p className="text-xs text-[#B3BDD8]">الأقسام المعرفية</p>
            <p className="text-2xl font-bold text-[#F1F3FA] tabular-nums mt-1">{stats.categoriesCount}</p>
            <p className="text-xs text-[#8E9BBF] mt-1">مخلوطة تلقائياً داخل كل مرحلة</p>
          </div>
          <div className="py-5 px-4">
            <p className="text-xs text-[#B3BDD8]">أنماط الأسئلة المدعومة</p>
            <p className="text-2xl font-bold text-[#F1F3FA] tabular-nums mt-1">{stats.typesCount}</p>
            <p className="text-xs text-[#8E9BBF] mt-1">بواجهة مخصصة لكل نمط سؤال</p>
          </div>
          <div className="py-5 px-4">
            <p className="text-xs text-[#B3BDD8]">ملفات المشروع الموثّقة</p>
            <p className="text-2xl font-bold text-[#60A5FA] tabular-nums mt-1">{stats.filesCount}</p>
            <p className="text-xs text-[#8E9BBF] mt-1">Kotlin · Compose · Room · Tests · CI</p>
          </div>
        </section>

        {/* Calm Showcase: 3D Player Characters, Age Adaptation & Zero Manual Typing */}
        <section className="rounded-2xl border border-[#CFAF5C]/20 bg-[#131D33] p-6 space-y-5">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="text-lg font-bold text-[#E6CC7E]">شخصيات ثلاثية الأبعاد وتجربة مخصّصة حسب العمر</h2>
              <p className="text-xs text-[#9BA8C2] mt-1">
                عند أول تشغيل يختار اللاعب اسمه وعمره وشخصيته (قابلة للتعديل في الإعدادات)، وتُلغى أسئلة الإدخال اليدوي المربكة لصالح خيارات نقر فورية.
              </p>
            </div>
            <span className="text-xs text-[#E6CC7E] font-medium">
              0 أسئلة إدخال يدوي · 82 سؤالاً مبسّطاً للأطفال
            </span>
          </div>
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
            {AVATARS_3D_PREVIEW.map((av) => (
              <div
                key={av.id}
                className="rounded-xl border border-[#CFAF5C]/20 bg-[#0D1426] p-3 text-center space-y-2"
              >
                <div className="overflow-hidden rounded-lg border border-[#CFAF5C]/25 aspect-square bg-[#131D33]">
                  <img
                    src={av.src}
                    alt={av.title}
                    referrerPolicy="no-referrer"
                    className="h-full w-full object-cover"
                  />
                </div>
                <div>
                  <p className="text-sm font-bold text-[#EDF1F7]">{av.title}</p>
                  <p className="text-xs text-[#9BA8C2]">{av.note}</p>
                </div>
              </div>
            ))}
          </div>
          <div className="border-t border-[#CFAF5C]/15 pt-4 flex flex-wrap items-center justify-between gap-3 text-xs text-[#B3BDD8]">
            <span>الفئات العمرية: أطفال (6–12 سنة) · شباب (13–17 سنة) · كبار (18+ سنة)</span>
            <span className="text-[#E6CC7E]">شريط ثناء وتحفيز تلقائي باسم اللاعب يختفي بعد ثوانٍ</span>
          </div>
        </section>

        {/* Interactive Explorer */}
        <section id="explorer" className="space-y-6">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <h2 className="text-2xl font-bold text-[#F4F6FC]">استعراض محتويات مشروع Android الأصلي</h2>
            <div className="flex items-center gap-1 rounded-lg bg-[#141B3A] p-1 border border-[#D4AF37]/15">
              {(
                [
                  { id: 'files', label: 'هيكل الملفات', icon: Code2 },
                  { id: 'questions', label: 'بنك الأسئلة', icon: BookOpen },
                  { id: 'play', label: 'تجربة الألغاز ومنع التكرار', icon: Sparkles },
                  { id: 'biomes', label: 'خريطة المراحل', icon: Map },
                  { id: 'hotspot', label: 'Hotspot وAI', icon: Wifi }
                ] as const
              ).map(({ id, label, icon: Icon }) => (
                <button
                  key={id}
                  type="button"
                  onClick={() => setActiveTab(id)}
                  className={`inline-flex items-center gap-1.5 rounded-md px-3 py-1.5 text-xs font-semibold transition-colors whitespace-nowrap shrink-0 ${
                    activeTab === id
                      ? 'bg-[#D4AF37] text-[#0B1026]'
                      : 'text-[#B3BDD8] hover:text-[#F1F3FA]'
                  }`}
                >
                  <Icon className="h-3.5 w-3.5" />
                  {label}
                </button>
              ))}
            </div>
          </div>

          {activeTab === 'files' && (
            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div className="flex flex-wrap items-center gap-1.5">
                  {layers.map((layer) => (
                    <button
                      key={layer}
                      type="button"
                      onClick={() => setLayerFilter(layer)}
                      className={`rounded-md px-2.5 py-1 text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                        layerFilter === layer
                          ? 'bg-[#2563EB] text-white'
                          : 'bg-[#141B3A] text-[#B3BDD8] hover:text-white'
                      }`}
                    >
                      {layer}
                    </button>
                  ))}
                </div>
                <div className="relative w-full sm:w-64">
                  <Search className="h-4 w-4 text-[#8E9BBF] absolute right-3 top-2.5 pointer-events-none" />
                  <input
                    type="text"
                    value={fileQuery}
                    onChange={(e) => setFileQuery(e.target.value)}
                    placeholder="بحث في مسار الملف أو وصفه..."
                    className="w-full rounded-lg border border-[#D4AF37]/20 bg-[#141B3A] py-2 pr-9 pl-3 text-xs text-[#F1F3FA] placeholder:text-[#7E8BB0] focus:border-[#D4AF37] focus:outline-none"
                  />
                </div>
              </div>

              <div className="overflow-x-auto rounded-xl border border-[#D4AF37]/15 bg-[#111733]">
                <table className="w-full text-right text-sm">
                  <thead className="border-b border-[#D4AF37]/15 bg-[#141B3A] text-xs text-[#B3BDD8]">
                    <tr>
                      <th className="py-3 px-4 font-semibold">المسار</th>
                      <th className="py-3 px-4 font-semibold whitespace-nowrap">الطبقة</th>
                      <th className="py-3 px-4 font-semibold">الدور البرمجي</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-[#D4AF37]/10">
                    {filteredFiles.map((file) => (
                      <tr key={file.path} className="hover:bg-[#192247]/70 transition-colors">
                        <td className="py-2.5 px-4 font-mono text-xs text-[#F4D35E] whitespace-nowrap" dir="ltr">
                          {file.path}
                        </td>
                        <td className="py-2.5 px-4 text-xs text-[#60A5FA] whitespace-nowrap">{file.layer}</td>
                        <td className="py-2.5 px-4 text-xs text-[#D5DCF0]">{file.summaryAr}</td>
                      </tr>
                    ))}
                    {filteredFiles.length === 0 && (
                      <tr>
                        <td colSpan={3} className="py-8 text-center text-xs text-[#8E9BBF]">
                          لا توجد ملفات مطابقة للبحث الحالي.
                        </td>
                      </tr>
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {activeTab === 'questions' && (
            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div className="flex flex-wrap items-center gap-2">
                  <select
                    value={categoryFilter}
                    onChange={(e) => setCategoryFilter(e.target.value)}
                    className="rounded-lg border border-[#D4AF37]/25 bg-[#141B3A] px-3 py-2 text-xs text-[#F1F3FA] focus:border-[#D4AF37] focus:outline-none"
                  >
                    <option value="ALL">جميع الأقسام ({QUESTIONS.length})</option>
                    <option value="VISUAL_ONLY">الأسئلة البصرية بالصور ({QUESTIONS.filter((q) => q.imageKey).length})</option>
                    {Object.entries(CATEGORY_LABELS_AR).map(([code, label]) => (
                      <option key={code} value={code}>
                        {label}
                      </option>
                    ))}
                  </select>
                  <select
                    value={questionTypeFilter}
                    onChange={(e) => setQuestionTypeFilter(e.target.value)}
                    className="rounded-lg border border-[#D4AF37]/25 bg-[#141B3A] px-3 py-2 text-xs text-[#F1F3FA] focus:border-[#D4AF37] focus:outline-none"
                  >
                    <option value="ALL">جميع الأنماط</option>
                    <option value="ODD_ONE_OUT">الكلمة الدخيلة (كراش)</option>
                    <option value="SCRAMBLED_WORD">حروف مبعثرة (كراش)</option>
                    <option value="SEQUENCE_PATTERN">الأنماط والتسلسل</option>
                    <option value="LOGIC_PUZZLE">ألغاز ذهنية ومنطقية</option>
                    <option value="PROVERB">أمثال شعبية وعربية</option>
                    <option value="WORD_MATCH">توصيل الكلمات</option>
                    <option value="MINI_CROSSWORD">كلمات متقاطعة مصغّرة</option>
                    <option value="MULTIPLE_CHOICE">اختيار من متعدد</option>
                    <option value="TRUE_FALSE">صح أو خطأ</option>
                  </select>
                </div>
                <div className="relative w-full sm:w-72">
                  <Search className="h-4 w-4 text-[#8E9BBF] absolute right-3 top-2.5 pointer-events-none" />
                  <input
                    type="text"
                    value={questionQuery}
                    onChange={(e) => setQuestionQuery(e.target.value)}
                    placeholder="ابحث داخل نص السؤال..."
                    className="w-full rounded-lg border border-[#D4AF37]/20 bg-[#141B3A] py-2 pr-9 pl-3 text-xs text-[#F1F3FA] placeholder:text-[#7E8BB0] focus:border-[#D4AF37] focus:outline-none"
                  />
                </div>
              </div>

              <div className="grid gap-3 md:grid-cols-2">
                {filteredQuestions.slice(0, 24).map((q) => {
                  const shown = revealedIds.has(q.id);
                  return (
                    <div
                      key={q.id}
                      className="rounded-xl border border-[#D4AF37]/15 bg-[#141B3A] p-4 flex flex-col justify-between gap-3"
                    >
                      <div className="space-y-2">
                        <div className="flex items-center justify-between text-xs text-[#B3BDD8]">
                          <span>
                            {CATEGORY_LABELS_AR[q.category] ?? q.category} · {TYPE_LABELS_AR[q.type] ?? q.type}
                          </span>
                          <span className="tabular-nums text-[#D4AF37]">{DIFF_AR[q.difficulty] ?? q.difficulty}</span>
                        </div>
                        {q.imageKey && <QuestionVisual imageKey={q.imageKey} alt={q.text} />}
                        <p className="text-sm font-semibold text-[#F4F6FC] leading-relaxed">{q.text}</p>
                        {shown && (
                          <div className="border-t border-[#D4AF37]/15 pt-2 space-y-1 text-xs">
                            <p className="text-[#34D399] font-bold">الإجابة: {q.correctAnswer}</p>
                            {q.explanation && <p className="text-[#D5DCF0]">{q.explanation}</p>}
                            {q.source && <p className="text-[#D4AF37]">المصدر: {q.source}</p>}
                          </div>
                        )}
                      </div>
                      <button
                        type="button"
                        onClick={() => toggleReveal(q.id)}
                        className="self-start text-xs font-semibold text-[#60A5FA] hover:text-[#93C5FD] transition-colors"
                      >
                        {shown ? 'إخفاء الإجابة' : 'إظهار الإجابة والمصدر'}
                      </button>
                    </div>
                  );
                })}
              </div>
              {filteredQuestions.length > 24 && (
                <p className="text-xs text-[#8E9BBF]">
                  يُعرض أول 24 سؤالاً من أصل <span className="tabular-nums text-[#F4D35E]">{filteredQuestions.length}</span> مطابقة —
                  يمكنك تنزيل كامل الملف عبر زر <code className="font-mono">stages_1000.json</code>.
                </p>
              )}
            </div>
          )}

          {activeTab === 'play' && (
            <PuzzleRunnerPanel bank={QUESTIONS} duplicateRemovedCount={REMOVED_DUPLICATES_COUNT} />
          )}

          {activeTab === 'biomes' && (
            <div className="space-y-4">
              <div className="rounded-xl border border-[#D4AF37]/25 bg-[#141B3A] p-5 flex flex-col sm:flex-row items-center gap-6">
                <div className="relative h-28 w-28 shrink-0 flex items-center justify-center">
                  <svg
                    viewBox="0 0 120 120"
                    className="h-28 w-28"
                    role="img"
                    aria-label="شعار بوصلة المعرفة الأسطرلابية"
                  >
                    <defs>
                      <radialGradient id="fakkirAura" cx="50%" cy="50%" r="50%">
                        <stop offset="0%" stopColor="#D4AF37" stopOpacity="0.38" />
                        <stop offset="65%" stopColor="#5B21B6" stopOpacity="0.14" />
                        <stop offset="100%" stopColor="#0B1026" stopOpacity="0" />
                      </radialGradient>
                      <radialGradient id="fakkirMedallion" cx="50%" cy="50%" r="50%">
                        <stop offset="0%" stopColor="#5B21B6" />
                        <stop offset="100%" stopColor="#0B1026" />
                      </radialGradient>
                      <linearGradient id="fakkirNeedleNorth" x1="0%" y1="0%" x2="0%" y2="100%">
                        <stop offset="0%" stopColor="#FFFFFF" />
                        <stop offset="100%" stopColor="#F4D35E" />
                      </linearGradient>
                    </defs>

                    <circle cx="60" cy="60" r="36" fill="none" stroke="#D4AF37" strokeWidth="1.4" className="fakkir-ripple" />
                    <circle cx="60" cy="60" r="36" fill="none" stroke="#60A5FA" strokeWidth="1.1" className="fakkir-ripple-delayed" />
                    <circle cx="60" cy="60" r="56" fill="url(#fakkirAura)" />

                    <g className="fakkir-orbit">
                      <circle cx="60" cy="60" r="46" fill="none" stroke="#D4AF37" strokeOpacity="0.65" strokeWidth="2.2" />
                      {[0, 45, 90, 135, 180, 225, 270, 315].map((deg) => {
                        const rad = (deg * Math.PI) / 180;
                        const isCardinal = deg % 90 === 0;
                        const inner = isCardinal ? 38.6 : 41.4;
                        return (
                          <line
                            key={deg}
                            x1={60 + inner * Math.cos(rad)}
                            y1={60 + inner * Math.sin(rad)}
                            x2={60 + 46 * Math.cos(rad)}
                            y2={60 + 46 * Math.sin(rad)}
                            stroke={isCardinal ? '#F4D35E' : '#D4AF37'}
                            strokeOpacity={isCardinal ? 1 : 0.7}
                            strokeWidth={isCardinal ? 2.6 : 1.5}
                            strokeLinecap="round"
                          />
                        );
                      })}
                      <circle cx="60" cy="14" r="3.6" fill="#F4D35E" />
                      <circle cx="60" cy="106" r="2.2" fill="#D4AF37" fillOpacity="0.85" />
                    </g>

                    <g className="fakkir-orbit-rev">
                      <path
                        d="M 93.8 69.1 A 35 35 0 0 1 35.3 84.7"
                        fill="none"
                        stroke="#60A5FA"
                        strokeOpacity="0.78"
                        strokeWidth="2.2"
                        strokeLinecap="round"
                      />
                      <path
                        d="M 26.2 50.9 A 35 35 0 0 1 84.7 35.3"
                        fill="none"
                        stroke="#D4AF37"
                        strokeOpacity="0.78"
                        strokeWidth="2.2"
                        strokeLinecap="round"
                      />
                    </g>

                    <circle cx="60" cy="60" r="30.5" fill="url(#fakkirMedallion)" />

                    <polygon
                      points="60,34 86,60 60,86 34,60"
                      fill="#D4AF37"
                      fillOpacity="0.22"
                      stroke="#D4AF37"
                      strokeWidth="1.9"
                      strokeLinejoin="round"
                    />
                    <polygon
                      points="78.4,41.6 78.4,78.4 41.6,78.4 41.6,41.6"
                      fill="#D4AF37"
                      fillOpacity="0.22"
                      stroke="#F4D35E"
                      strokeOpacity="0.85"
                      strokeWidth="1.9"
                      strokeLinejoin="round"
                    />

                    <g className="fakkir-needle">
                      <polygon points="60,35.5 54.5,60 65.5,60" fill="url(#fakkirNeedleNorth)" />
                      <polygon points="60,81 55,60 65,60" fill="#2563EB" fillOpacity="0.95" />
                    </g>

                    <circle cx="60" cy="60" r="5.6" fill="#0B1026" />
                    <circle cx="60" cy="60" r="4" fill="#F4D35E" />
                    <circle cx="59" cy="59" r="1.6" fill="#FFFFFF" />
                  </svg>
                </div>

                <div className="space-y-1.5 text-center sm:text-right">
                  <p className="text-xs font-medium text-[#D4AF37]">
                    الهوية البصرية الجديدة لمؤشر الخريطة والتنقل
                  </p>
                  <h3 className="text-lg font-bold text-[#F4F6FC]">بوصلة المعرفة الأسطرلابية</h3>
                  <p className="text-xs leading-relaxed text-[#B3BDD8] max-w-2xl">
                    تم استبدال مجسّم الرجل الآلي ببوصلة فلكية ذهبية بنجمة مثمّنة وحلقات دوّارة متعاكسة، تتفاعل لونياً مع حالة اللعب، مع موجات نبض ذهبية على المرحلة النشطة وهالات للمحطات المميزة (كل 50 و100 مرحلة) وانتقالات سلسة داعمة لاتجاه RTL مع احترام إعداد تقليل الحركة.
                  </p>
                </div>
              </div>

              <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
                {STAGE_BIOMES.map((biome, index) => (
                  <div
                    key={biome.name}
                    className="rounded-xl border border-[#D4AF37]/15 bg-[#141B3A] p-4 space-y-2"
                  >
                    <div className="flex items-center justify-between text-xs text-[#B3BDD8]">
                      <span className="tabular-nums">عالم {index + 1}</span>
                      <span style={{ color: biome.color }} className="tabular-nums font-semibold">
                        {biome.range}
                      </span>
                    </div>
                    <h3 className="text-base font-bold text-[#F4F6FC]">{biome.name}</h3>
                    <p className="text-xs text-[#B3BDD8]">الصعوبة: {biome.difficulty}</p>
                  </div>
                ))}
                <div className="sm:col-span-2 lg:col-span-4 rounded-xl border border-[#D4AF37]/20 bg-[#111733] p-4 text-xs text-[#D5DCF0] flex flex-wrap items-center justify-between gap-3">
                  <span>
                    1,000 سؤال ولغز فريد · سؤال أو لغز واحد لكل مرحلة دون تكرار · محطات مكافآت خاصة كل 50 و100 مرحلة.
                  </span>
                  <span className="text-[#F4D35E] font-semibold tabular-nums">
                    الحد القابل للتوسع داخل StageEngine.kt: 5,000+ مرحلة
                  </span>
                </div>
              </div>
            </div>
          )}

          {activeTab === 'hotspot' && (
            <div className="grid gap-4 md:grid-cols-2">
              <div className="rounded-xl border border-[#D4AF37]/15 bg-[#141B3A] p-5 space-y-2">
                <h3 className="text-base font-bold text-[#F4D35E]">اللعب الجماعي المحلي عبر Hotspot</h3>
                <p className="text-xs text-[#D5DCF0] leading-relaxed">
                  منفّذ داخل <code className="font-mono text-[#F4D35E]">multiplayer/</code> دون أي إنترنت أو خوادم خارجية:
                </p>
                <ul className="space-y-1.5 text-xs text-[#B3BDD8] pt-1">
                  <li>· اكتشاف تلقائي فوري دون كتابة IP: بوابة Hotspot + بث UDP + NSD بـ MulticastLock + مسح /24.</li>
                  <li>· انضمام بلمسة واحدة يعرض اسم الصديق وشخصيته ثلاثية الأبعاد (مع خيار IP يدوي مطوي للاحتياط).</li>
                  <li>· نقل TCP مستقر بقناة إرسال FIFO متسلسلة ونبض PING وعزل رسائل الفحص لمنع الخروج عند بدء اللعب.</li>
                  <li>· إبقاء الشاشة مضاءة أثناء التحدي، مع دعم المواجهة المباشرة والتناوب وإعادة اللعب مباشرة.</li>
                  <li>· المضيف هو المرجع الوحيد مع منع تكرار النقاط ومناسبة الأسئلة لعمر اللاعبين.</li>
                </ul>
              </div>
              <div className="rounded-xl border border-[#D4AF37]/15 bg-[#141B3A] p-5 space-y-2">
                <h3 className="text-base font-bold text-[#60A5FA]">الخصم الافتراضي (AiOpponentEngine)</h3>
                <div className="divide-y divide-[#D4AF37]/10 text-xs pt-1">
                  {[
                    { name: 'فكّور المتدرّب (مبتدئ)', acc: '50%', time: '4.8 – 10.5 ث' },
                    { name: 'فكّور الباحث (متوسط)', acc: '68%', time: '3.4 – 8.2 ث' },
                    { name: 'فكّور الحكيم (محترف)', acc: '82%', time: '2.4 – 6.2 ث' },
                    { name: 'فكّور الأسطورة (أسطوري)', acc: '91%', time: '1.7 – 4.6 ث' }
                  ].map((bot) => (
                    <div key={bot.name} className="flex items-center justify-between py-2">
                      <span className="text-[#F1F3FA]">{bot.name}</span>
                      <span className="tabular-nums text-[#B3BDD8]">
                        دقة {bot.acc} · {bot.time}
                      </span>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          )}
        </section>

        {/* GitHub Actions APK Build Steps */}
        <section id="apk-guide" className="rounded-2xl border border-[#D4AF37]/25 bg-[#141B3A] p-6 space-y-5">
          <div className="flex items-start justify-between gap-4 flex-wrap">
            <div>
              <h2 className="text-xl font-bold text-[#F4D35E]">استخراج ملف Fakkir-Android.apk عبر GitHub Actions</h2>
              <p className="text-xs text-[#B3BDD8] mt-1">
                خطوات واضحة لتنزيل APK الحقيقي مباشرة من هاتفك دون الحاجة لحاسوب.
              </p>
            </div>
            <div className="flex items-center gap-2 text-xs text-[#34D399]">
              <ShieldCheck className="h-4 w-4" />
              <span>لا توجد مفاتيح توقيع داخل المستودع</span>
            </div>
          </div>

          <div className="grid gap-4 md:grid-cols-4">
            {[
              { step: '01', title: 'ربط GitHub', desc: 'اضغط زر GitHub الظاهر في المحادثة لرفع المشروع كاملاً إلى مستودعك.' },
              { step: '02', title: 'فتح Actions', desc: 'افتح المستودع من هاتفك وادخل تبويب Actions لمتابعة البناء التلقائي.' },
              { step: '03', title: 'اختيار التشغيل الناجح', desc: 'اختر آخر تشغيل لـ Build Fakkir Android APK بعد نجاح الاختبارات.' },
              { step: '04', title: 'تنزيل وتثبيت APK', desc: 'من قسم Artifacts نزّل Fakkir-Android.apk وفك الضغط وثبّته على هاتفك.' }
            ].map((item) => (
              <div key={item.step} className="space-y-1.5 border-t border-[#D4AF37]/20 pt-3">
                <p className="font-mono text-xs text-[#D4AF37] tabular-nums">{item.step}</p>
                <h3 className="text-sm font-bold text-[#F4F6FC]">{item.title}</h3>
                <p className="text-xs text-[#B3BDD8] leading-relaxed">{item.desc}</p>
              </div>
            ))}
          </div>

          <div className="flex flex-wrap items-center gap-4 border-t border-[#D4AF37]/15 pt-4 text-xs text-[#B3BDD8]">
            <span className="inline-flex items-center gap-1.5"><Smartphone className="h-4 w-4 text-[#D4AF37]" /> Android 8.0 (API 26) فأحدث</span>
            <span className="inline-flex items-center gap-1.5"><Check className="h-4 w-4 text-[#34D399]" /> دعم RTL كامل دون إعلانات أو Firebase</span>
            <span className="inline-flex items-center gap-1.5 font-mono" dir="ltr">.github/workflows/build-apk.yml</span>
          </div>
        </section>

        {/* Developer Info Card */}
        <section id="developer" className="rounded-2xl border border-[#2563EB]/30 bg-[#111733] p-6 flex flex-col md:flex-row md:items-center md:justify-between gap-6">
          <div className="space-y-2">
            <p className="text-xs text-[#D4AF37]">عن اللعبة والمطور</p>
            <h2 className="text-2xl font-bold text-[#F4F6FC]">عبدالمجيد الصبياني</h2>
            <p className="text-xs text-[#8E9BBF]" dir="ltr">Developed by Abdulmajeed Al-Sabyani</p>
            <p className="text-sm text-[#D5DCF0]">
              مركز الصبياني فون · لبرمجة وصيانة الأجهزة الذكية
            </p>
            <p className="text-xs text-[#B3BDD8]">
              الموقع: المعرص – الشارع العام – أمام صيدلية دواكم المركزية.
            </p>
          </div>
          <a
            href="https://www.facebook.com/share/1FqGoWqQXH/"
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex items-center justify-center gap-2 rounded-lg bg-[#D4AF37] px-5 py-3 text-sm font-bold text-[#0B1026] hover:bg-[#F4D35E] transition-colors whitespace-nowrap shrink-0"
          >
            <ExternalLink className="h-4 w-4" />
            زيارة صفحة المطور
          </a>
        </section>
      </main>

      <footer className="border-t border-[#D4AF37]/15 mt-12">
        <div className="mx-auto max-w-6xl px-6 py-6 flex flex-wrap items-center justify-between gap-4 text-xs text-[#8E9BBF]">
          <span>فَكِّر – FAKKIR · مشروع Android Native مفتوح للهندسة والتوسع</span>
          <span>جميع بيانات اللعبة تُحفظ محلياً دون خوادم خارجية</span>
        </div>
      </footer>
    </div>
  );
}
