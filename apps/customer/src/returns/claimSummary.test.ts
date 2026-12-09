import { describe, expect, it } from "vitest";
import type { OrderItem } from "../api/commerceTypes";
import { INITIAL_CLAIM_DRAFT } from "./claimSteps";
import { claimSummaryMessage } from "./claimSummary";

const line = { productTitle: "Wide knit coat", size: "M", color: "Black" } as OrderItem;
const t = (key: string, args?: Record<string, string | number>) => `${key}${args ? JSON.stringify(args) : ""}`;

describe("claimSummaryMessage", () => {
  it("lists product, kind, reason, payer with amount and quantity on separate lines", () => {
    const draft = { ...INITIAL_CLAIM_DRAFT, kind: "EXCHANGE" as const, qty: 2 };
    const text = claimSummaryMessage(line, draft, "SIZE_MISMATCH", t);
    expect(text.split("\n")).toEqual([
      "returns.claim.summary",
      "Wide knit coat · M/Black",
      "returns.kind.EXCHANGE · returns.reason.SIZE_MISMATCH",
      'returns.claim.payerLabel · returns.claim.payer.BUYER{"amount":"₩6,000"}',
      'returns.claim.qtyOf{"qty":2}',
    ]);
  });

  it("names the seller as payer for seller-fault reasons and appends the tell-us-more note", () => {
    const draft = { ...INITIAL_CLAIM_DRAFT, reasonNote: " Waist too tight " };
    const text = claimSummaryMessage(line, draft, "DEFECTIVE", t);
    expect(text).toContain("returns.claim.payer.SELLER");
    expect(text.endsWith("Waist too tight")).toBe(true);
  });
});
