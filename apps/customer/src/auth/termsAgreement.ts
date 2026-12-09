/** Agreement items in the order the prototype lists them (C-07). */
export const TERMS_ITEMS = ["terms", "privacy", "age14", "marketing"] as const;
export type TermsItem = (typeof TERMS_ITEMS)[number];
export type TermsState = Record<TermsItem, boolean>;

/** Three required items gate signup; marketing is the only optional one. */
const REQUIRED: readonly TermsItem[] = ["terms", "privacy", "age14"];

export const NO_TERMS: TermsState = { terms: false, privacy: false, age14: false, marketing: false };

export const allAgreed = (s: TermsState): boolean => TERMS_ITEMS.every((k) => s[k]);
export const requiredAgreed = (s: TermsState): boolean => REQUIRED.every((k) => s[k]);
export const toggleAll = (s: TermsState): TermsState => {
  const next = !allAgreed(s);
  return { terms: next, privacy: next, age14: next, marketing: next };
};
export const toggleItem = (s: TermsState, item: TermsItem): TermsState => ({ ...s, [item]: !s[item] });
