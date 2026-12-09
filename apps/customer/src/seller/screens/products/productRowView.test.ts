import { describe, expect, it } from "vitest";
import { discountCellLabel, formatListDate } from "./productRowView";

const t = (key: string, args?: Record<string, string | number>) => `${key}${args ? JSON.stringify(args) : ""}`;

describe("discountCellLabel", () => {
  it("shows the dash when no period discount is open", () => {
    expect(discountCellLabel({ activeDiscount: null }, t)).toBe("seller.productList.noDiscount");
  });

  it("shows the rate and the end date", () => {
    const endsAt = new Date(2026, 11, 14, 23, 59).toISOString();
    expect(discountCellLabel({ activeDiscount: { percent: 18, endsAt } }, t)).toBe(
      'sellerDiscount.rate{"percent":18} · sellerDiscount.activeUntil{"date":"12/14"}',
    );
  });
});

describe("formatListDate", () => {
  it("formats the registration date as local YYYY-MM-DD", () => {
    expect(formatListDate(new Date(2026, 10, 2, 9).toISOString(), "-")).toBe("2026-11-02");
  });

  it("falls back when the product has no date", () => {
    expect(formatListDate(undefined, "-")).toBe("-");
  });
});
