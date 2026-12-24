import React, { useMemo, useState } from 'react';
import { AlertTriangle, CheckCircle2, Play, RotateCcw, Settings, Sparkles } from 'lucide-react';
import {
  getShuffledOptions,
  hasValidCrosswordPayload,
  hasValidWordMatchPayload,
  loadUsedHistory,
  resetUsedHistory,
  selectRoundQuestions,
  UnifiedQuestion,
  UsedHistoryRecord
} from '../lib/questionEngine';
import { CATEGORY_LABELS_AR, TYPE_LABELS_AR } from '../data/projectManifest';

interface PuzzleRunnerPanelProps {
  bank: UnifiedQuestion[];
  duplicateRemovedCount: number;
}

const AGE_LABELS: Record<'ALL' | 'KIDS' | 'YOUTH' | 'ADULTS', string> = {
  ALL: 'الكل (عائلي)',
  KIDS: 'أطفال (6–12)',
  YOUTH: 'شباب (13–17)',
  ADULTS: 'كبار (18+)'
};

function WordMatchInteractive({
  q,
  locked,
  onSolve
}: {
  q: UnifiedQuestion;
  locked: boolean;
  onSolve: (answer: string) => void;
}) {
  const pairs = q.payload?.pairs || [];
  const shuffledRight = useMemo(() => {
    const rights = pairs.map((p) => p.right);
    return [...rights].sort((a, b) => a.localeCompare(b, 'ar'));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [q.id]);

  const [selectedLeft, setSelectedLeft] = useState<string | null>(null);
  const [matched, setMatched] = useState<Record<string, string>>({});
  const [wrongKey, setWrongKey] = useState<string | null>(null);

  const handleRightClick = (rightVal: string) => {
    if (locked || !selectedLeft) return;
    const expected = pairs.find((p) => p.left === selectedLeft)?.right;
    if (expected === rightVal) {
      const next = { ...matched, [selectedLeft]: rightVal };
      setMatched(next);
      setSelectedLeft(null);
      setWrongKey(null);
      if (Object.keys(next).length === pairs.length) {
        onSolve(q.correctAnswer);
      }
    } else {
      setWrongKey(`${selectedLeft}|${rightVal}`);
    }
  };

  return (
    <div className="space-y-3">
      <p className="text-xs text-[#9BA8C2] text-center">
        اختر عنصراً من اليمين ثم اضغط على ما يطابقه من اليسار
      </p>
      <div className="grid grid-cols-2 gap-3">
        <div className="space-y-2">
          {pairs.map((pair) => {
            const isMatched = Boolean(matched[pair.left]);
            const isSelected = selectedLeft === pair.left;
            const isWrong = wrongKey?.startsWith(`${pair.left}|`);
            return (
              <button
                key={pair.left}
                type="button"
                disabled={locked || isMatched}
                onClick={() => {
                  setWrongKey(null);
                  setSelectedLeft(isSelected ? null : pair.left);
                }}
                className={`w-full rounded-xl border px-3 py-3 text-sm font-semibold transition-colors ${
                  isMatched
                    ? 'border-[#34D399] bg-[#34D399]/15 text-[#34D399]'
                    : isWrong
                    ? 'border-[#EF4444] bg-[#EF4444]/15 text-[#FCA5A5]'
                    : isSelected
                    ? 'border-[#D4AF37] bg-[#D4AF37]/20 text-[#F4D35E]'
                    : 'border-[#CFAF5C]/25 bg-[#0D1426] text-[#EDF1F7] hover:border-[#D4AF37]'
                }`}
              >
                {pair.left}
              </button>
            );
          })}
        </div>
        <div className="space-y-2">
          {shuffledRight.map((rightVal) => {
            const isMatched = Object.values(matched).includes(rightVal);
            const isWrong = wrongKey?.endsWith(`|${rightVal}`);
            return (
              <button
                key={rightVal}
                type="button"
                disabled={locked || isMatched || !selectedLeft}
                onClick={() => handleRightClick(rightVal)}
                className={`w-full rounded-xl border px-3 py-3 text-sm font-semibold transition-colors ${
                  isMatched
                    ? 'border-[#34D399] bg-[#34D399]/15 text-[#34D399]'
                    : isWrong
                    ? 'border-[#EF4444] bg-[#EF4444]/15 text-[#FCA5A5]'
                    : 'border-[#CFAF5C]/20 bg-[#111733] text-[#EDF1F7] hover:border-[#60A5FA] disabled:opacity-60'
                }`}
              >
                {rightVal}
              </button>
            );
          })}
        </div>
      </div>
      <p className="text-xs text-center text-[#E6CC7E] tabular-nums">
        التقدم: {Object.keys(matched).length} / {pairs.length}
      </p>
    </div>
  );
}

function MiniCrosswordInteractive({
  q,
  options,
  locked,
  onSelectAnswer
}: {
  q: UnifiedQuestion;
  options: string[];
  locked: boolean;
  onSelectAnswer: (opt: string) => void;
}) {
  const size = q.payload?.crosswordSize || 3;
  const grid = q.payload?.crosswordGrid || [];
  const clues = q.payload?.crosswordClues || [];

  return (
    <div className="space-y-4">
      <div className="flex flex-col items-center gap-1.5" dir="rtl">
        {Array.from({ length: size }).map((_, r) => {
          const rowChars = Array.from(grid[r] || '');
          return (
            <div key={r} className="flex gap-1.5">
              {Array.from({ length: size }).map((__, c) => {
                const ch = rowChars[c] || '#';
                const blocked = ch === '#';
                const clueNum = clues.find((cl) => cl.row === r && cl.col === c)?.number;
                return (
                  <div
                    key={`${r}-${c}`}
                    className={`relative flex h-12 w-12 items-center justify-center rounded-lg border text-lg font-bold ${
                      blocked
                        ? 'border-[#CFAF5C]/10 bg-[#0B1026]/50'
                        : locked
                        ? 'border-[#34D399] bg-[#34D399]/15 text-[#F4F6FC]'
                        : 'border-[#D4AF37]/60 bg-[#0D1426] text-[#9BA8C2]'
                    }`}
                  >
                    {!blocked && clueNum && !locked && (
                      <span className="absolute right-1 top-0.5 text-[10px] font-semibold text-[#D4AF37]">
                        {clueNum}
                      </span>
                    )}
                    {!blocked ? (locked ? ch : '؟') : ''}
                  </div>
                );
              })}
            </div>
          );
        })}
      </div>

      <div className="grid gap-2 sm:grid-cols-2">
        {clues.map((cl, idx) => (
          <div key={idx} className="rounded-lg border border-[#CFAF5C]/20 bg-[#0D1426] p-3 text-xs space-y-1">
            <p className="font-bold text-[#E6CC7E]">
              {cl.number} ({cl.direction === 'ACROSS' ? 'أفقي' : 'عمودي'})
            </p>
            <p className="text-[#D5DCF0]">{cl.clue}</p>
            {locked && <p className="text-[#34D399] font-semibold">الحل: {cl.answer}</p>}
          </div>
        ))}
      </div>

      <div className="grid gap-2 sm:grid-cols-2">
        {options.map((opt) => (
          <button
            key={opt}
            type="button"
            disabled={locked}
            onClick={() => onSelectAnswer(opt)}
            className={`rounded-xl border px-3 py-2.5 text-sm font-semibold transition-colors ${
              locked && opt === q.correctAnswer
                ? 'border-[#34D399] bg-[#34D399]/15 text-[#34D399]'
                : 'border-[#60A5FA]/40 bg-[#0D1426] text-[#EDF1F7] hover:border-[#D4AF37]'
            }`}
          >
            {opt}
          </button>
        ))}
      </div>
    </div>
  );
}

export function PuzzleRunnerPanel({ bank, duplicateRemovedCount }: PuzzleRunnerPanelProps) {
  const [history, setHistory] = useState<UsedHistoryRecord>(() => loadUsedHistory());
  const [ageGroup, setAgeGroup] = useState<'ALL' | 'KIDS' | 'YOUTH' | 'ADULTS'>('ALL');
  const [category, setCategory] = useState<string>('ALL');
  const [typeFilter, setTypeFilter] = useState<string>('ALL');
  const [stageNum, setStageNum] = useState<number>(1);
  const [roundQuestions, setRoundQuestions] = useState<UnifiedQuestion[]>([]);
  const [roundIndex, setRoundIndex] = useState<number>(0);
  const [selectedAnswer, setSelectedAnswer] = useState<string | null>(null);
  const [score, setScore] = useState<number>(0);
  const [exhaustionNotice, setExhaustionNotice] = useState<string | null>(null);
  const [showSettingsBox, setShowSettingsBox] = useState<boolean>(false);
  const [resetMessage, setResetMessage] = useState<string | null>(null);
  const [confirmReset, setConfirmReset] = useState<boolean>(false);

  const activeQuestion = roundQuestions[roundIndex] || null;
  const activeOptions = useMemo(
    () => (activeQuestion ? getShuffledOptions(activeQuestion) : []),
    [activeQuestion]
  );
  const roundFinished = roundQuestions.length > 0 && roundIndex >= roundQuestions.length;

  const startRound = (nextStageNumber: number) => {
    const isFullJourney = ageGroup === 'ALL' && category === 'ALL' && typeFilter === 'ALL';
    if (isFullJourney && bank.length > 0) {
      const idx = (Math.max(1, nextStageNumber) - 1) % bank.length;
      const challenge = bank[idx];
      const nextIds = history.usedIds.includes(challenge.id) ? history.usedIds : [...history.usedIds, challenge.id];
      const nextHistory: UsedHistoryRecord = {
        usedIds: nextIds,
        usedNormalizedTexts: history.usedNormalizedTexts,
        updatedAt: Date.now()
      };
      try {
        window.localStorage.setItem('fakkir_used_history_v1', JSON.stringify(nextHistory));
      } catch {
        // Ignore storage errors
      }
      setHistory(nextHistory);
      setRoundQuestions([challenge]);
      setRoundIndex(0);
      setSelectedAnswer(null);
      setScore(0);
      setStageNum(nextStageNumber);
      setExhaustionNotice(
        nextStageNumber > bank.length
          ? 'أكملت جميع المراحل الـ 1000 دون تكرار! بدأت جولة جديدة من البنك.'
          : null
      );
      setResetMessage(null);
      return;
    }

    const res = selectRoundQuestions({
      bank,
      count: 1,
      history,
      ageGroup,
      category,
      typeFilter
    });
    setHistory(res.updatedHistory);
    setRoundQuestions(res.questions);
    setRoundIndex(0);
    setSelectedAnswer(null);
    setScore(0);
    setStageNum(nextStageNumber);
    setExhaustionNotice(res.exhaustedNoticeAr);
    setResetMessage(null);
  };

  const handleAnswer = (answer: string) => {
    if (!activeQuestion || selectedAnswer !== null) return;
    setSelectedAnswer(answer);
    if (answer === activeQuestion.correctAnswer) {
      setScore((prev) => prev + 100);
    }
  };

  const handleNext = () => {
    setSelectedAnswer(null);
    setRoundIndex((prev) => prev + 1);
  };

  const handleConfirmResetHistory = () => {
    const cleared = resetUsedHistory();
    setHistory(cleared);
    setConfirmReset(false);
    setResetMessage('تمت إعادة ضبط سجل الأسئلة والألغاز المستخدمة بنجاح.');
  };

  return (
    <div className="space-y-4">
      <div className="rounded-xl border border-[#CFAF5C]/25 bg-[#141B3A] p-5 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h3 className="text-base font-bold text-[#F4D35E] flex items-center gap-2">
              <Sparkles className="h-4 w-4" />
              تجربة المراحل ومنع التكرار المباشر (محفوظ محلياً في localStorage)
            </h3>
            <p className="text-xs text-[#B3BDD8] mt-1">
              السجل الحالي: <span className="text-[#F4D35E] font-bold tabular-nums">{history.usedIds.length}</span> سؤال تم عرضه من أصل{' '}
              <span className="text-[#EDF1F7] font-bold tabular-nums">{bank.length}</span> فريد
              {duplicateRemovedCount > 0 ? ` · تم حذف ${duplicateRemovedCount} مكرر آلياً` : ' · 0 تكرار داخلي'}.
            </p>
          </div>
          <button
            type="button"
            onClick={() => setShowSettingsBox((v) => !v)}
            className="inline-flex items-center gap-1.5 rounded-lg border border-[#CFAF5C]/30 bg-[#0D1426] px-3 py-2 text-xs font-semibold text-[#E6CC7E] hover:border-[#D4AF37]"
          >
            <Settings className="h-3.5 w-3.5" />
            إعدادات السجل
          </button>
        </div>

        {showSettingsBox && (
          <div className="rounded-lg border border-[#CFAF5C]/25 bg-[#0D1426] p-4 space-y-3">
            <p className="text-xs text-[#D5DCF0]">
              يتم الاحتفاظ بسجل الأسئلة التي ظهرت في الجلسات السابقة داخل المتصفح لمنع تكرارها تلقائياً، ولا يُعاد ضبطه إلا من هنا فقط أو عند استنفاد كامل البنك.
            </p>
            {!confirmReset ? (
              <button
                type="button"
                onClick={() => setConfirmReset(true)}
                className="inline-flex items-center gap-1.5 rounded-lg bg-[#5B21B6] px-3.5 py-2 text-xs font-bold text-white hover:bg-[#6D28D9]"
              >
                <RotateCcw className="h-3.5 w-3.5" />
                إعادة ضبط سجل التكرار
              </button>
            ) : (
              <div className="flex flex-wrap items-center gap-2">
                <span className="text-xs text-[#FDE047]">تأكيد تصفير سجل الأسئلة السابقة؟</span>
                <button
                  type="button"
                  onClick={handleConfirmResetHistory}
                  className="rounded-lg bg-[#D4AF37] px-3 py-1.5 text-xs font-bold text-[#0B1026]"
                >
                  نعم، أعد الضبط
                </button>
                <button
                  type="button"
                  onClick={() => setConfirmReset(false)}
                  className="rounded-lg border border-[#CFAF5C]/25 px-3 py-1.5 text-xs text-[#B3BDD8]"
                >
                  إلغاء
                </button>
              </div>
            )}
            {resetMessage && <p className="text-xs text-[#34D399] font-semibold">{resetMessage}</p>}
          </div>
        )}

        <div className="grid gap-3 sm:grid-cols-3">
          <select
            value={ageGroup}
            onChange={(e) => setAgeGroup(e.target.value as 'ALL' | 'KIDS' | 'YOUTH' | 'ADULTS')}
            className="rounded-lg border border-[#CFAF5C]/25 bg-[#0D1426] px-3 py-2 text-xs text-[#EDF1F7]"
          >
            {Object.entries(AGE_LABELS).map(([k, label]) => (
              <option key={k} value={k}>
                الفئة العمرية: {label}
              </option>
            ))}
          </select>

          <select
            value={category}
            onChange={(e) => setCategory(e.target.value)}
            className="rounded-lg border border-[#CFAF5C]/25 bg-[#0D1426] px-3 py-2 text-xs text-[#EDF1F7]"
          >
            <option value="ALL">القسم: جميع الأقسام</option>
            {Object.entries(CATEGORY_LABELS_AR).map(([code, label]) => (
              <option key={code} value={code}>
                {label}
              </option>
            ))}
          </select>

          <select
            value={typeFilter}
            onChange={(e) => setTypeFilter(e.target.value)}
            className="rounded-lg border border-[#CFAF5C]/25 bg-[#0D1426] px-3 py-2 text-xs text-[#EDF1F7]"
          >
            <option value="ALL">النوع: كل الأسئلة والألغاز</option>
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

        <button
          type="button"
          onClick={() => startRound(roundQuestions.length > 0 ? stageNum + 1 : stageNum)}
          className="inline-flex items-center gap-2 rounded-lg bg-[#D4AF37] px-5 py-2.5 text-sm font-bold text-[#0B1026] hover:bg-[#F4D35E] transition-colors"
        >
          <Play className="h-4 w-4" />
          {roundQuestions.length === 0 ? 'بدء المرحلة 1 (سؤال أو لغز واحد دون تكرار)' : `بدء المرحلة ${stageNum + 1} دون تكرار`}
        </button>
      </div>

      {exhaustionNotice && (
        <div className="rounded-xl border border-[#F59E0B]/50 bg-[#F59E0B]/15 p-4 text-xs text-[#FDE047] flex items-center gap-2">
          <AlertTriangle className="h-4 w-4 shrink-0" />
          <span>{exhaustionNotice}</span>
        </div>
      )}

      {activeQuestion && (
        <div className="rounded-xl border border-[#CFAF5C]/25 bg-[#141B3A] p-5 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-[#B3BDD8]">
            <span>
              المرحلة {stageNum} من {bank.length} · سؤال أو لغز واحد
            </span>
            <span className="text-[#F4D35E] font-semibold">
              {CATEGORY_LABELS_AR[activeQuestion.category] ?? activeQuestion.category} ·{' '}
              {TYPE_LABELS_AR[activeQuestion.type] ?? activeQuestion.type}
            </span>
          </div>

          <p className="text-base font-bold text-[#F4F6FC] leading-relaxed text-center">
            {activeQuestion.text}
          </p>

          {activeQuestion.type === 'PROVERB' && activeQuestion.payload?.proverbStart && (
            <p className="text-center text-sm text-[#E6CC7E] font-semibold">
              « {activeQuestion.payload.proverbStart} »
            </p>
          )}

          {activeQuestion.type === 'SCRAMBLED_WORD' &&
            Array.isArray(activeQuestion.payload?.scrambledLetters) &&
            activeQuestion.payload!.scrambledLetters!.length > 0 && (
              <div className="space-y-2">
                <p className="text-center text-xs text-[#60A5FA]">
                  رتّب الحروف ذهنياً لتكوين الكلمة الصحيحة
                </p>
                <div className="flex flex-wrap items-center justify-center gap-2" dir="rtl">
                  {activeQuestion.payload!.scrambledLetters!.map((ch, idx) => (
                    <div
                      key={`${activeQuestion.id}-ltr-${idx}`}
                      className="flex h-11 w-11 items-center justify-center rounded-xl border border-[#D4AF37]/80 bg-[#0D1426] text-lg font-extrabold text-[#F4D35E]"
                    >
                      {ch}
                    </div>
                  ))}
                </div>
              </div>
            )}

          {activeQuestion.type === 'ODD_ONE_OUT' && (
            <p className="text-center text-xs text-[#60A5FA]">
              ثلاثة خيارات تنتمي لمجموعة واحدة — اكتشف الدخيل بينها
            </p>
          )}

          {activeQuestion.type === 'SEQUENCE_PATTERN' && (
            <p className="text-center text-xs text-[#60A5FA]">
              تحدّي الأنماط: استنتج القاعدة الرياضية للحد التالي
            </p>
          )}

          {activeQuestion.type === 'WORD_MATCH' && hasValidWordMatchPayload(activeQuestion) ? (
            <WordMatchInteractive
              key={activeQuestion.id}
              q={activeQuestion}
              locked={selectedAnswer !== null}
              onSolve={handleAnswer}
            />
          ) : activeQuestion.type === 'MINI_CROSSWORD' && hasValidCrosswordPayload(activeQuestion) ? (
            <MiniCrosswordInteractive
              key={activeQuestion.id}
              q={activeQuestion}
              options={activeOptions}
              locked={selectedAnswer !== null}
              onSelectAnswer={handleAnswer}
            />
          ) : (
            <div className="grid gap-2.5 sm:grid-cols-2">
              {activeOptions.map((opt) => {
                const isCorrect = opt === activeQuestion.correctAnswer;
                const isPicked = selectedAnswer === opt;
                return (
                  <button
                    key={opt}
                    type="button"
                    disabled={selectedAnswer !== null}
                    onClick={() => handleAnswer(opt)}
                    className={`rounded-xl border px-4 py-3 text-sm font-semibold transition-colors ${
                      selectedAnswer !== null && isCorrect
                        ? 'border-[#34D399] bg-[#34D399]/15 text-[#34D399]'
                        : selectedAnswer !== null && isPicked && !isCorrect
                        ? 'border-[#EF4444] bg-[#EF4444]/15 text-[#FCA5A5]'
                        : 'border-[#CFAF5C]/25 bg-[#0D1426] text-[#EDF1F7] hover:border-[#D4AF37]'
                    }`}
                  >
                    {opt}
                  </button>
                );
              })}
            </div>
          )}

          {selectedAnswer !== null && (
            <div
              className={`rounded-lg border p-4 space-y-2 text-xs ${
                selectedAnswer === activeQuestion.correctAnswer
                  ? 'border-[#34D399]/50 bg-[#34D399]/10'
                  : 'border-[#EF4444]/50 bg-[#EF4444]/10'
              }`}
            >
              <p className="font-bold text-[#F4F6FC] flex items-center gap-1.5">
                <CheckCircle2 className="h-4 w-4 text-[#34D399]" />
                {selectedAnswer === activeQuestion.correctAnswer
                  ? 'إجابة صحيحة! (+100 نقطة)'
                  : `الإجابة الصحيحة: ${activeQuestion.correctAnswer}`}
              </p>
              {activeQuestion.explanation && (
                <p className="text-[#D5DCF0] leading-relaxed">{activeQuestion.explanation}</p>
              )}
              <button
                type="button"
                onClick={handleNext}
                className="rounded-lg bg-[#D4AF37] px-4 py-2 text-xs font-bold text-[#0B1026]"
              >
                {roundIndex + 1 >= roundQuestions.length ? 'عرض ملخص المرحلة' : 'السؤال التالي'}
              </button>
            </div>
          )}
        </div>
      )}

      {roundFinished && (
        <div className="rounded-xl border border-[#34D399]/40 bg-[#141B3A] p-5 text-center space-y-3">
          <h4 className="text-lg font-bold text-[#F4D35E]">انتهت المرحلة {stageNum} بنجاح!</h4>
          <p className="text-sm text-[#EDF1F7]">
            نتيجتك: <span className="font-bold text-[#34D399] tabular-nums">{score}</span> /{' '}
            <span className="tabular-nums">{roundQuestions.length * 100}</span>
          </p>
          <p className="text-xs text-[#B3BDD8]">
            جميع أسئلة هذه المرحلة حُفظت في سجل منع التكرار ولن تتكرر عند الضغط على المرحلة التالية.
          </p>
          <button
            type="button"
            onClick={() => startRound(stageNum + 1)}
            className="inline-flex items-center gap-2 rounded-lg bg-[#D4AF37] px-5 py-2.5 text-sm font-bold text-[#0B1026]"
          >
            <Play className="h-4 w-4" />
            الانتقال إلى المرحلة {stageNum + 1}
          </button>
        </div>
      )}
    </div>
  );
}
