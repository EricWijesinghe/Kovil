/** Payment choice at checkout. The server stays method-agnostic: Toss reports the method on confirm. */
export type EasyPayProvider = "TOSSPAY" | "KAKAOPAY" | "NAVERPAY";

export type PaySelection =
  | { method: "CARD" }
  | { method: "VIRTUAL_ACCOUNT" }
  | { method: "EASY_PAY"; provider: EasyPayProvider };

/** Foreign cards use the standard CARD path; there is no separate foreign-card method. */
export const PAY_SELECTIONS: readonly PaySelection[] = [
  { method: "CARD" },
  { method: "VIRTUAL_ACCOUNT" },
  { method: "EASY_PAY", provider: "TOSSPAY" },
  { method: "EASY_PAY", provider: "KAKAOPAY" },
  { method: "EASY_PAY", provider: "NAVERPAY" },
];

export const DEFAULT_PAY_SELECTION: PaySelection = { method: "CARD" };

export const sameSelection = (a: PaySelection, b: PaySelection): boolean =>
  a.method === b.method && (a.method !== "EASY_PAY" || (b.method === "EASY_PAY" && a.provider === b.provider));
