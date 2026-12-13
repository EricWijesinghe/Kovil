import type { StyleSurveyAnswers } from "../api/styleSurvey";

/** In-memory answers carried across the four quiz screens. Lost on app kill, which is fine: quiz restarts. */
export interface StyleQuizDraft {
  styles: string[];
  categories: string[];
  sizeSystem: SizeSystem | null;
  size: string | null;
  waist: string | null;
  heightCm: number | null;
  budget: { minKrw: number; maxKrw: number } | null;
}

export const MIN_STYLES = 2;
export const SIZE_SYSTEMS = ["US", "EU", "UK", "JP"] as const;
export type SizeSystem = (typeof SIZE_SYSTEMS)[number];

const EMPTY: StyleQuizDraft = { styles: [], categories: [], sizeSystem: null, size: null, waist: null, heightCm: null, budget: null };
let draft: StyleQuizDraft = EMPTY;

export const getStyleQuizDraft = (): StyleQuizDraft => draft;
export const updateStyleQuizDraft = (patch: Partial<StyleQuizDraft>): StyleQuizDraft => {
  draft = { ...draft, ...patch };
  return draft;
};
export const resetStyleQuizDraft = (): void => {
  draft = EMPTY;
};

/** Style step needs at least MIN_STYLES picks. Other steps allow Next with nothing picked. */
export const canContinueFromStyles = (d: StyleQuizDraft): boolean => d.styles.length >= MIN_STYLES;

/** Maps the draft to the survey body. Skipped steps send null (or empty for categories). */
export const toSurveyAnswers = (d: StyleQuizDraft): StyleSurveyAnswers => ({
  styles: d.styles,
  categories: d.categories,
  sizeSystem: d.sizeSystem,
  size: d.size,
  waist: d.waist,
  heightCm: d.heightCm,
  budgetMinKrw: d.budget?.minKrw ?? null,
  budgetMaxKrw: d.budget?.maxKrw ?? null,
});
