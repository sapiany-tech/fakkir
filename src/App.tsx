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
  Wifi
} from 'lucide-react';
import seedQuestions from './data/questions_seed.json';
import {
  ANDROID_PROJECT_FILES,
  CATEGORY_LABELS_AR,
  ProjectFileEntry,
  STAGE_BIOMES,
  TYPE_LABELS_AR
} from './data/projectManifest';

interface SeedQuestion {
  id: string;
  text: string;
  category: string;
  type: string;
  difficulty: string;
  correctAnswer: string;
  wrongAnswers: string[];
  hint?: string | null;
  explanation?: string | null;
  source?: string | null;
  reviewStatus: string;
}

const QUESTIONS = seedQuestions as SeedQuestion[];

const DIFF_AR: Record<string, string> = {
  EASY: 'سهلة',
  MEDIUM: 'متوسطة',
  HARD: 'صعبة',
  EXPERT: 'محترفة',
  LEGENDARY: 'أسطورية'
};

type SectionTab = 'files' | 'questions' | 'biomes' | 'hotspot';
type LayerFilter = 'الكل' | ProjectFileEntry['layer'];

export default function App() {
  const [activeTab, setActiveTab] = useState<SectionTab>('files');
  const [layerFilter, setLayerFilter] = useState<LayerFilter>('الكل');
  const [fileQuery, setFileQuery] = useState('');
  const [categoryFilter, setCategoryFilter] = useState<string>('ALL');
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
      const matchCat = categoryFilter === 'ALL' || q.category === categoryFilter;
      const s = questionQuery.trim();
      const matchText = !s || q.text.includes(s) || q.correctAnswer.includes(s);
      return matchCat && matchText;
    });
  }, [categoryFilter, questionQuery]);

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
    link.download = 'questions_seed.json';
    link.click();
    URL.revokeObjectURL(url);
  };

  const layers: LayerFilter[] = ['الكل', 'GitHub Actions', 'Gradle', 'قاعدة البيانات', 'المحركات', 'الشبكة المحلية', 'واجهات Compose', 'الموارد', 'الاختبارات'];

  return (
    <div dir="rtl" className="min-h-screen bg-[#0B1026] text-[#F1F3FA]">
      {/* Strict 3-Zone Top Bar */}
      <header className="sticky top-0 z-20 border-b border-[#D4AF37]/15 bg-[#0B1026]/95 backdrop-blur-sm">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-8 px-6 py-4">
          <a href="#top" className="text-xl font-extrabold tracking-tight text-[#F4D35E] whitespace-nowrap shrink-0">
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
                تنزيل questions_seed.json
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

        {/* Interactive Explorer */}
        <section id="explorer" className="space-y-6">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <h2 className="text-2xl font-bold text-[#F4F6FC]">استعراض محتويات مشروع Android الأصلي</h2>
            <div className="flex items-center gap-1 rounded-lg bg-[#141B3A] p-1 border border-[#D4AF37]/15">
              {(
                [
                  { id: 'files', label: 'هيكل الملفات', icon: Code2 },
                  { id: 'questions', label: 'بنك الأسئلة', icon: BookOpen },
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
                <select
                  value={categoryFilter}
                  onChange={(e) => setCategoryFilter(e.target.value)}
                  className="rounded-lg border border-[#D4AF37]/25 bg-[#141B3A] px-3 py-2 text-xs text-[#F1F3FA] focus:border-[#D4AF37] focus:outline-none"
                >
                  <option value="ALL">جميع الأقسام ({QUESTIONS.length})</option>
                  {Object.entries(CATEGORY_LABELS_AR).map(([code, label]) => (
                    <option key={code} value={code}>
                      {label}
                    </option>
                  ))}
                </select>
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
                  يمكنك تنزيل كامل الملف عبر زر <code className="font-mono">questions_seed.json</code>.
                </p>
              )}
            </div>
          )}

          {activeTab === 'biomes' && (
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
                  كل مرحلة تحتوي افتراضياً على 5 أسئلة ممزوجة من عدة أقسام · محطات مكافآت خاصة كل 50 و100 مرحلة.
                </span>
                <span className="text-[#F4D35E] font-semibold tabular-nums">
                  الحد القابل للتوسع داخل StageEngine.kt: 5,000+ مرحلة
                </span>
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
                  <li>· TCP Socket على المنفذ المحلي 45454 مع بث UDP Discovery وNSD/mDNS.</li>
                  <li>· إدخال عنوان IP يدوياً كبديل مضمون على جميع واجهات Android.</li>
                  <li>· نظامان: المواجهة المباشرة والمواجهة بالتناوب.</li>
                  <li>· المضيف هو المرجع الوحيد ولا تُرسل الإجابة الصحيحة قبل انتهاء السؤال.</li>
                  <li>· مهلة إعادة اتصال 20 ثانية ومنع احتساب النقاط المكرر عبر RoundScoreGuard.</li>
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
