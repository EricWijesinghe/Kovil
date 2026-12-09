import { describe, expect, it, vi } from "vitest";
import type { OrderItem } from "../api/commerceTypes";
import type { ReturnView } from "../api/returns";
import { INITIAL_CLAIM_DRAFT } from "./claimSteps";

vi.mock("../api/sellerChat", () => ({
  openChatThread: vi.fn(async () => ({ id: "thread-1" })),
  sendChatMessage: vi.fn(async () => ({})),
}));

import { openChatThread, sendChatMessage } from "../api/sellerChat";
import { claimSummaryText, openClaimChat } from "./claimChat";

const line = { productTitle: "Washed straight denim", size: "26", color: "Light blue" } as OrderItem;
const created = { id: "0190a000-0000-7000-8000-00000000abcd", sellerId: 7, orderId: "order-1" } as ReturnView;
const t = (key: string, params?: Record<string, string | number>) => `${key}${params ? JSON.stringify(params) : ""}`;

describe("claimSummaryText", () => {
  it("lists product, kind, reason, shipping payer, quantity and the buyer's note", () => {
    const text = claimSummaryText(line, { ...INITIAL_CLAIM_DRAFT, qty: 2, note: "Waist is tight" }, "SIZE_MISMATCH", created.id, t);
    expect(text.split("\n")).toEqual([
      "returns.claim.summary · 0190a000",
      "Washed straight denim · 26/Light blue",
      "returns.kind.RETURN · returns.reason.SIZE_MISMATCH",
      "returns.claim.payerLabel · returns.claim.payer.BUYER",
      'returns.claim.qtyOf{"qty":2}',
      "Waist is tight",
    ]);
  });

  it("omits the note line when none was written", () => {
    const text = claimSummaryText(line, { ...INITIAL_CLAIM_DRAFT, note: "   " }, "DEFECTIVE", created.id, t);
    expect(text.split("\n")).toHaveLength(5);
    expect(text).toContain("returns.claim.payer.SELLER");
  });
});

describe("openClaimChat", () => {
  it("opens the order thread with the seller and posts the summary into it", async () => {
    await expect(openClaimChat("tok", created, "summary")).resolves.toBe("thread-1");
    expect(openChatThread).toHaveBeenCalledWith("tok", 7, "order-1");
    expect(sendChatMessage).toHaveBeenCalledWith("tok", "thread-1", "summary");
  });
});
