export const TERMS_ITEMS = ["terms", "privacy", "marketing"] as const;
export type TermsItem = (typeof TERMS_ITEMS)[number];
export type TermsState = Record<TermsItem, boolean>;

/** Marketing is optional; the other two gate signup. */
const REQUIRED: readonly TermsItem[] = ["terms", "privacy"];

export const allAgreed = (s: TermsState): boolean => TERMS_ITEMS.every((k) => s[k]);
export const requiredAgreed = (s: TermsState): boolean => REQUIRED.every((k) => s[k]);
export const toggleAll = (s: TermsState): TermsState => {
  const next = !allAgreed(s);
  return { terms: next, privacy: next, marketing: next };
};
export const toggleItem = (s: TermsState, item: TermsItem): TermsState => ({ ...s, [item]: !s[item] });
