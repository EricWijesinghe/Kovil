import type { RegDraft } from "./regDraft";

/** Every registration step receives the whole draft and one setter. */
export type RegDraftSetter = <K extends keyof RegDraft>(key: K, value: RegDraft[K]) => void;

export interface RegStepProps {
  draft: RegDraft;
  set: RegDraftSetter;
  /** Server product id once the draft exists; null until the first save creates it. */
  productId: string | null;
}

/** Add or remove one value from a multi-select list. Returns a new array. */
export const toggleValue = (list: string[], value: string): string[] =>
  list.includes(value) ? list.filter((v) => v !== value) : [...list, value];
