import { describe, expect, it } from "vitest";
import { type DealForm, toDealRequest, validateDealForm, validateItemForm } from "./dealRules";

const now = new Date("2026-12-07T00:00:00Z");
const valid: DealForm = { title: "Flash", startsAt: "2026-12-07T10:00", endsAt: "2026-12-07T12:00" };
const item = {
  skuPublicId: "0190f2a4-7b3c-7d4e-8f50-123456789abc",
  dealPrice: "30000",
  stockCap: "5",
  perUserLimit: "1",
};

describe("validateDealForm", () => {
  it("accepts a future window", () => {
    expect(validateDealForm(valid, now)).toEqual([]);
  });

  it("rejects a window that does not end after it starts", () => {
    expect(validateDealForm({ ...valid, endsAt: valid.startsAt }, now)).toEqual(["window"]);
  });

  it("rejects a deal that already ended", () => {
    expect(validateDealForm({ ...valid, startsAt: "2026-12-01T10:00", endsAt: "2026-12-01T12:00" }, now)).toEqual([
      "pastEnd",
    ]);
  });
});

describe("toDealRequest", () => {
  it("trims the title and emits ISO instants", () => {
    const req = toDealRequest({ ...valid, title: " Flash " });
    expect(req.title).toBe("Flash");
    expect(req.endsAt.endsWith("Z")).toBe(true);
  });
});

describe("validateItemForm", () => {
  it("accepts positive integers and a UUID SKU", () => {
    expect(validateItemForm(item)).toEqual([]);
  });

  it("flags a non-UUID SKU and zero or fractional counts", () => {
    expect(validateItemForm({ ...item, skuPublicId: "12", stockCap: "0", perUserLimit: "1.5" })).toEqual([
      "sku",
      "stockCap",
      "perUserLimit",
    ]);
  });
});
