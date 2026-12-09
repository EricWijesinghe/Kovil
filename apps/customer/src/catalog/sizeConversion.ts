import type { SizeReference } from "../api/types";
import { SIZE_SYSTEMS, getStyleQuizDraft, type SizeSystem } from "../quiz/styleQuizDraft";

/** Mirror of backend SizeConversion.TOPS (Korean top sizes). The style quiz needs it before any product is open. */
export const TOP_REFERENCE: readonly SizeReference[] = [
  { size: "55", us: "4", eu: "34", uk: "6", jp: "7" },
  { size: "66", us: "8", eu: "36", uk: "10", jp: "9" },
  { size: "77", us: "12", eu: "38", uk: "14", jp: "11" },
  { size: "88", us: "14", eu: "40", uk: "16", jp: "13" },
];

const KEY = { US: "us", EU: "eu", UK: "uk", JP: "jp" } as const satisfies Record<SizeSystem, keyof SizeReference>;

const isSystem = (v: unknown): v is SizeSystem => (SIZE_SYSTEMS as readonly unknown[]).includes(v);

/** The system the member chose in the style quiz; null when they have not chosen one. */
export const preferredSizeSystem = (): SizeSystem | null => {
  const v = getStyleQuizDraft().sizeSystem;
  return isSystem(v) ? v : null;
};

/** Reference for one Korean size in the member's system, e.g. "US 8", or null when no reference exists. */
export function rowConversion(refs: readonly SizeReference[] | undefined, size: string, system: SizeSystem | null): string | null {
  if (!system) return null;
  const ref = refs?.find((r) => r.size === size);
  return ref ? `${system} ${ref[KEY[system]]}` : null;
}

/** Variant chip label: the member's system size with the Korean size small in brackets, else the raw size. */
export function sizeLabel(refs: readonly SizeReference[] | undefined, size: string, system: SizeSystem | null): string {
  const conv = rowConversion(refs, size, system);
  return conv ? `${conv} (KR ${size})` : size;
}

/** Quiz chip label: the chosen system's size in brackets with the Korean size, or the Korean size alone. */
export function quizSizeLabel(ref: SizeReference, system: SizeSystem | null): string {
  return system ? `${ref[KEY[system]]} (${ref.size})` : ref.size;
}
