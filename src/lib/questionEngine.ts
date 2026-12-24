export interface MatchPair {
  left: string;
  right: string;
}

export interface CrosswordClue {
  number: number;
  direction: 'ACROSS' | 'DOWN' | string;
  row: number;
  col: number;
  clue: string;
  answer: string;
}

export interface QuestionPayload {
  pairs?: MatchPair[];
  crosswordSize?: number;
  crosswordGrid?: string[];
  crosswordClues?: CrosswordClue[];
  proverbStart?: string | null;
  proverbMeaning?: string | null;
  logicSteps?: string[];
  scrambledLetters?: string[];
}

export interface UnifiedQuestion {
  id: string;
  category: string;
  ageGroup?: 'KIDS' | 'YOUTH' | 'ADULTS' | 'ALL' | string | null;
  difficulty: 'EASY' | 'MEDIUM' | 'HARD' | 'EXPERT' | 'LEGENDARY' | string;
  type: string;
  prompt?: string;
  text: string;
  payload?: QuestionPayload | null;
  answer?: string;
  correctAnswer: string;
  wrongAnswers?: string[];
  hint?: string | null;
  explanation?: string | null;
  source?: string | null;
  imageKey?: string | null;
  reviewStatus?: string;
}

export interface UsedHistoryRecord {
  usedIds: string[];
  usedNormalizedTexts: string[];
  updatedAt: number;
}

export interface SelectionResult {
  questions: UnifiedQuestion[];
  bankExhausted: boolean;
  exhaustedNoticeAr: string | null;
  resetUsedHistory: boolean;
  updatedHistory: UsedHistoryRecord;
}

const HISTORY_STORAGE_KEY = 'fakkir_used_history_v1';

export const BANK_EXHAUSTED_NOTICE_AR =
  'أكملت جميع الأسئلة والألغاز المتاحة دون تكرار! تم فتح البنك من جديد لمتابعة التحدي.';

/**
 * Unified Arabic text normalization: removes tashkeel, tatweel, punctuation, extra spaces,
 * and unifies hamza forms, taa marbuta, and alef maqsura so near-duplicate phrasings are caught.
 */
export function normalizeQuestionText(input: string): string {
  return String(input || '')
    .trim()
    .replace(/[\u064B-\u065F\u0670\u0640]/g, '')
    .replace(/[أإآ]/g, 'ا')
    .replace(/ة/g, 'ه')
    .replace(/ى/g, 'ي')
    .replace(/[^\p{L}\p{N}\s]/gu, ' ')
    .replace(/\s+/g, ' ')
    .trim()
    .toLowerCase();
}

export function hasValidWordMatchPayload(q: UnifiedQuestion): boolean {
  const pairs = q.payload?.pairs;
  return Boolean(
    Array.isArray(pairs) &&
      pairs.length >= 2 &&
      pairs.every((p) => p && p.left?.trim() && p.right?.trim())
  );
}

export function hasValidCrosswordPayload(q: UnifiedQuestion): boolean {
  const p = q.payload;
  return Boolean(
    p &&
      typeof p.crosswordSize === 'number' &&
      p.crosswordSize >= 2 &&
      Array.isArray(p.crosswordGrid) &&
      p.crosswordGrid.length === p.crosswordSize &&
      Array.isArray(p.crosswordClues) &&
      p.crosswordClues.length > 0 &&
      p.crosswordClues.every((c) => c.clue?.trim() && c.answer?.trim())
  );
}

export function isQuestionSuitableForAge(q: UnifiedQuestion, ageGroup: 'ALL' | 'KIDS' | 'YOUTH' | 'ADULTS'): boolean {
  if (ageGroup === 'ALL') return true;
  const explicit = String(q.ageGroup || '').toUpperCase();
  if (explicit && explicit !== 'ALL') {
    if (ageGroup === 'KIDS') return explicit === 'KIDS';
    if (ageGroup === 'YOUTH') return explicit === 'KIDS' || explicit === 'YOUTH';
    return true;
  }
  if (ageGroup === 'KIDS') return q.difficulty === 'EASY';
  if (ageGroup === 'YOUTH') return ['EASY', 'MEDIUM', 'HARD'].includes(q.difficulty);
  return true;
}

/**
 * Automatically deduplicates the combined question bank by both unique ID and normalizedText,
 * logging a console warning whenever internal duplicates are detected and stripped.
 */
export function deduplicateQuestionBank(rawList: UnifiedQuestion[]): {
  unique: UnifiedQuestion[];
  removedIds: string[];
} {
  const seenIds = new Set<string>();
  const seenTexts = new Set<string>();
  const unique: UnifiedQuestion[] = [];
  const removedIds: string[] = [];

  for (const item of rawList) {
    const cleanText = String(item.text || item.prompt || '').trim();
    const cleanAnswer = String(item.correctAnswer || item.answer || '').trim();
    const cleanId = String(item.id || '').trim();
    const norm = normalizeQuestionText(cleanText);

    if (!cleanId || !cleanText || !cleanAnswer) {
      removedIds.push(cleanId || '<missing-fields>');
      console.warn('[FAKKIR][BANK] Skipped incomplete question:', cleanId || item);
      continue;
    }

    if (seenIds.has(cleanId) || (norm && seenTexts.has(norm))) {
      removedIds.push(cleanId);
      console.warn(`[FAKKIR][DEDUP] Removed duplicate question id="${cleanId}" text="${cleanText.slice(0, 60)}"`);
      continue;
    }

    seenIds.add(cleanId);
    if (norm) seenTexts.add(norm);
    unique.push({
      ...item,
      id: cleanId,
      text: cleanText,
      prompt: cleanText,
      correctAnswer: cleanAnswer,
      answer: cleanAnswer,
      wrongAnswers: Array.isArray(item.wrongAnswers)
        ? Array.from(new Set(item.wrongAnswers.map((w) => String(w).trim()).filter(Boolean)))
        : []
    });
  }

  return { unique, removedIds };
}

export function loadUsedHistory(): UsedHistoryRecord {
  try {
    const raw = window.localStorage.getItem(HISTORY_STORAGE_KEY);
    if (!raw) return { usedIds: [], usedNormalizedTexts: [], updatedAt: 0 };
    const parsed = JSON.parse(raw) as Partial<UsedHistoryRecord>;
    return {
      usedIds: Array.isArray(parsed.usedIds) ? parsed.usedIds.map(String) : [],
      usedNormalizedTexts: Array.isArray(parsed.usedNormalizedTexts) ? parsed.usedNormalizedTexts.map(String) : [],
      updatedAt: typeof parsed.updatedAt === 'number' ? parsed.updatedAt : Date.now()
    };
  } catch {
    return { usedIds: [], usedNormalizedTexts: [], updatedAt: 0 };
  }
}

export function saveUsedHistory(record: UsedHistoryRecord): void {
  try {
    window.localStorage.setItem(HISTORY_STORAGE_KEY, JSON.stringify(record));
  } catch {
    // Ignore storage quota / privacy mode errors safely
  }
}

export function resetUsedHistory(): UsedHistoryRecord {
  const empty: UsedHistoryRecord = { usedIds: [], usedNormalizedTexts: [], updatedAt: Date.now() };
  try {
    window.localStorage.removeItem(HISTORY_STORAGE_KEY);
  } catch {
    // Safe fallback
  }
  return empty;
}

function shuffled<T>(arr: T[]): T[] {
  const copy = [...arr];
  for (let i = copy.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [copy[i], copy[j]] = [copy[j], copy[i]];
  }
  return copy;
}

export function getShuffledOptions(q: UnifiedQuestion): string[] {
  if (q.type === 'TRUE_FALSE') return ['صح', 'خطأ'];
  const list = [q.correctAnswer, ...(q.wrongAnswers || [])].filter(Boolean);
  return shuffled(Array.from(new Set(list)));
}

/**
 * Selects non-repeating questions across sessions & stages using BOTH `id` and `normalizedText`:
 * 1. Strictly excludes all seen items.
 * 2. Draws from matching age + category first, then borrows from alternative categories/levels.
 * 3. Only repeats after exhausting the entire bank, returning an explicit notice to show to the player.
 */
export function selectRoundQuestions(params: {
  bank: UnifiedQuestion[];
  count: number;
  history: UsedHistoryRecord;
  ageGroup: 'ALL' | 'KIDS' | 'YOUTH' | 'ADULTS';
  category: string;
  typeFilter?: string;
}): SelectionResult {
  const { bank, count, history, ageGroup, category, typeFilter = 'ALL' } = params;
  if (!bank.length || count <= 0) {
    return {
      questions: [],
      bankExhausted: false,
      exhaustedNoticeAr: null,
      resetUsedHistory: false,
      updatedHistory: history
    };
  }

  const usedIdSet = new Set(history.usedIds);
  const usedNormSet = new Set(history.usedNormalizedTexts);

  const isUnseen = (q: UnifiedQuestion) =>
    !usedIdSet.has(q.id) && !usedNormSet.has(normalizeQuestionText(q.text));

  const picked: UnifiedQuestion[] = [];
  const pickedIds = new Set<string>();
  const pickedNorms = new Set<string>();
  const pickedCats = new Set<string>();

  const addFrom = (pool: UnifiedQuestion[], diversify: boolean) => {
    for (const q of shuffled(pool)) {
      if (picked.length >= count) break;
      if (pickedIds.has(q.id)) continue;
      const nt = normalizeQuestionText(q.text);
      if (pickedNorms.has(nt)) continue;
      if (diversify && pickedCats.has(q.category)) continue;
      picked.push(q);
      pickedIds.add(q.id);
      pickedNorms.add(nt);
      pickedCats.add(q.category);
    }
  };

  const unseenAll = bank.filter(isUnseen);
  const unseenAge = unseenAll.filter((q) => isQuestionSuitableForAge(q, ageGroup));
  const unseenType = typeFilter === 'ALL' ? unseenAge : unseenAge.filter((q) => q.type === typeFilter);
  const unseenStrict = category === 'ALL' ? unseenType : unseenType.filter((q) => q.category === category);

  // Tier 1: strict filter
  addFrom(unseenStrict, true);
  addFrom(unseenStrict, false);

  // Tier 2: alternate categories inside age group + type
  if (picked.length < count) {
    addFrom(unseenType, true);
    addFrom(unseenType, false);
  }

  // Tier 3: alternate types/categories inside age group
  if (picked.length < count) {
    addFrom(unseenAge, true);
    addFrom(unseenAge, false);
  }

  // Tier 4: any remaining unseen question from the entire bank
  if (picked.length < count) {
    addFrom(unseenAll, true);
    addFrom(unseenAll, false);
  }

  // Tier 5: entire bank exhausted -> reset history and notify user clearly
  let exhausted = false;
  let didReset = false;
  let nextIds = [...history.usedIds];
  let nextNorms = [...history.usedNormalizedTexts];

  if (picked.length < count) {
    exhausted = true;
    didReset = true;
    nextIds = [];
    nextNorms = [];
    const agePool = bank.filter((q) => isQuestionSuitableForAge(q, ageGroup));
    const strictPool = category === 'ALL' ? agePool : agePool.filter((q) => q.category === category);
    addFrom(strictPool.length ? strictPool : agePool, true);
    addFrom(agePool.length ? agePool : bank, false);
    if (picked.length < count) addFrom(bank, false);
  }

  for (const q of picked) {
    if (!nextIds.includes(q.id)) nextIds.push(q.id);
    const nt = normalizeQuestionText(q.text);
    if (nt && !nextNorms.includes(nt)) nextNorms.push(nt);
  }

  const updatedHistory: UsedHistoryRecord = {
    usedIds: nextIds,
    usedNormalizedTexts: nextNorms,
    updatedAt: Date.now()
  };
  saveUsedHistory(updatedHistory);

  return {
    questions: picked,
    bankExhausted: exhausted,
    exhaustedNoticeAr: exhausted ? BANK_EXHAUSTED_NOTICE_AR : null,
    resetUsedHistory: didReset,
    updatedHistory
  };
}
