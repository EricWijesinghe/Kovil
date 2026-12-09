import { describe, expect, it } from "vitest";
import { canReply, draftErrors, toRequest } from "./supportModel";

const base = { source: "GENERAL" as const, category: "OTHER" as const, subject: "Size", body: "Help" };

describe("draftErrors", () => {
  it("accepts a general ticket with subject and body", () => {
    expect(draftErrors(base)).toEqual([]);
  });

  it("requires an order for ORDER tickets and a product for PRODUCT tickets", () => {
    expect(draftErrors({ ...base, source: "ORDER" })).toContain("support.error.orderRequired");
    expect(draftErrors({ ...base, source: "PRODUCT" })).toContain("support.error.productRequired");
    expect(draftErrors({ ...base, source: "ORDER", orderId: "o-1" })).toEqual([]);
  });

  it("rejects blank text", () => {
    expect(draftErrors({ ...base, subject: "   ", body: "" })).toEqual([
      "support.error.subjectRequired",
      "support.error.bodyRequired",
    ]);
  });
});

describe("toRequest", () => {
  it("drops a reference that does not match the source", () => {
    const req = toRequest({ ...base, orderId: "o-1", productId: "p-1" });
    expect(req).toEqual({ source: "GENERAL", category: "OTHER", subject: "Size", body: "Help" });
  });

  it("keeps the order id for ORDER tickets and trims text", () => {
    const req = toRequest({ ...base, source: "ORDER", subject: " Late ", orderId: "o-1" });
    expect(req).toMatchObject({ source: "ORDER", orderId: "o-1", subject: "Late" });
  });
});

describe("canReply", () => {
  it("is closed for CLOSED tickets only", () => {
    expect(canReply("CLOSED")).toBe(false);
    expect(canReply("RESOLVED")).toBe(true);
  });
});

describe("seller-not-responding tickets", () => {
  it("need an order source", () => {
    const seller = { ...base, category: "SELLER_NO_RESPONSE" as const };
    expect(draftErrors(seller)).toContain("support.error.orderRequired");
    expect(draftErrors({ ...seller, source: "ORDER", orderId: "o-1" })).toEqual([]);
  });
});
