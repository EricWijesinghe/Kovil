import { describe, expect, it } from "vitest";
import { bpToPercent, currentBpOf, dateIsValid, earliestIncreaseDate, percentToBp, pgRateText, feeTabsFor, readyLineKeys } from "./feeRules";

const NOW = new Date("2027-01-01T03:00:00Z");

describe("percentToBp", () => {
  it("converts typed percents to basis points", () => {
    expect(percentToBp("4", 3000)).toBe(400);
    expect(percentToBp("2.5", 3000)).toBe(250);
  });

  it("rejects blank, non-numeric and out-of-range input", () => {
    expect(percentToBp("", 3000)).toBeNull();
    expect(percentToBp("abc", 3000)).toBeNull();
    expect(percentToBp("-1", 3000)).toBeNull();
    expect(percentToBp("31", 3000)).toBeNull();
  });
});

describe("currentBpOf", () => {
  it("uses the newest effective row and skips pending ones", () => {
    const rows = [
      { categoryId: 7, rateBp: 400, effectiveFrom: "2027-02-01", pending: true },
      { categoryId: 7, rateBp: 300, effectiveFrom: "2026-01-01", pending: false },
    ];
    expect(currentBpOf(rows, 250)).toBe(300);
  });

  it("falls back to the default rate when only pending rows exist", () => {
    const rows = [{ categoryId: 7, rateBp: 400, effectiveFrom: "2027-02-01", pending: true }];
    expect(currentBpOf(rows, 250)).toBe(250);
  });
});

describe("dateIsValid", () => {
  it("lets cuts apply without a date", () => {
    expect(dateIsValid(400, 300, "", NOW)).toBe(true);
  });

  it("requires an increase date at or after the 30-day notice window", () => {
    expect(earliestIncreaseDate(NOW)).toBe("2027-01-31");
    expect(dateIsValid(300, 400, "2027-01-30", NOW)).toBe(false);
    expect(dateIsValid(300, 400, "2027-01-31", NOW)).toBe(true);
    expect(dateIsValid(300, 400, "", NOW)).toBe(false);
  });

  it("counts the notice window from the KST calendar day, not UTC", () => {
    // 2027-01-01 20:00 UTC is 2027-01-02 05:00 KST, so the window ends 2027-02-01.
    expect(earliestIncreaseDate(new Date("2027-01-01T20:00:00Z"))).toBe("2027-02-01");
  });
});

describe("bpToPercent", () => {
  it("renders bp as a percent string", () => {
    expect(bpToPercent(250)).toBe("2.5");
  });
});

describe("pgRateText", () => {
  it("shows the PG contract rate when set and a dash when not set", () => {
    expect(pgRateText(320)).toBe("3.2 %");
    expect(pgRateText(null)).toBe("-");
  });
});

describe("readyLineKeys", () => {
  it("returns only ready lines, in table order", () => {
    const order = ["OVERSEAS_CARD", "DOMESTIC_CARD", "BANK_TRANSFER"];
    expect(readyLineKeys({ BANK_TRANSFER: true, OVERSEAS_CARD: false, DOMESTIC_CARD: true }, order)).toEqual([
      "DOMESTIC_CARD",
      "BANK_TRANSFER",
    ]);
    expect(readyLineKeys({}, order)).toEqual([]);
  });
});

describe("feeTabsFor", () => {
  it("gives ADMIN and DEVELOPER every tab, commission first", () => {
    expect(feeTabsFor("ADMIN")).toEqual(["commission", "payment", "history"]);
    expect(feeTabsFor("DEVELOPER")).toEqual(["commission", "payment", "history"]);
  });

  it("gives 재무 (FINANCE) the payment fee tab and history, never commission editing", () => {
    expect(feeTabsFor("FINANCE")).toEqual(["payment", "history"]);
  });

  it("gives STAFF nothing", () => {
    expect(feeTabsFor("STAFF")).toEqual([]);
  });
});
