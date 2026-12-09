import { describe, expect, it } from "vitest";
import { isValidBusinessRegNo, isValidSalesRegNo, normalizeRegNo } from "./businessNo";

describe("isValidBusinessRegNo", () => {
  it("accepts a number whose check digit matches the NTS checksum", () => {
    // Digits 2,2,0,8,1,6,2,5,1 give weighted sum 83 + floor(1*5/10) = 83, so check digit = 7.
    expect(isValidBusinessRegNo("2208162517")).toBe(true);
  });

  it("accepts hyphenated input", () => {
    expect(isValidBusinessRegNo("220-81-62517")).toBe(true);
  });

  it("rejects a wrong check digit", () => {
    expect(isValidBusinessRegNo("2208162518")).toBe(false);
  });

  it("rejects wrong length and non-digits", () => {
    expect(isValidBusinessRegNo("220816251")).toBe(false);
    expect(isValidBusinessRegNo("22081625170")).toBe(false);
    expect(isValidBusinessRegNo("22081X2517")).toBe(false);
    expect(isValidBusinessRegNo("")).toBe(false);
  });

  it("uses the floor(d8 * 5 / 10) term so the 9th digit matters", () => {
    // Digit 8 = 9 adds floor(45/10) = 4 to the sum; without it the check digit would differ.
    const base = [2, 2, 0, 8, 1, 6, 2, 5, 9];
    const sum = base.reduce((a, d, i) => a + d * [1, 3, 7, 1, 3, 7, 1, 3, 5][i]!, 0) + 4;
    const check = (10 - (sum % 10)) % 10;
    expect(isValidBusinessRegNo(`${base.join("")}${check}`)).toBe(true);
  });
});

describe("normalizeRegNo", () => {
  it("strips hyphens and whitespace", () => {
    expect(normalizeRegNo(" 220-81 62517 ")).toBe("2208162517");
  });
});

describe("isValidSalesRegNo", () => {
  it("rejects empty because the mail-order report number is required on the application", () => {
    expect(isValidSalesRegNo("")).toBe(false);
    expect(isValidSalesRegNo("   ")).toBe(false);
  });

  it("accepts the 연도-지역-번호 shape", () => {
    expect(isValidSalesRegNo("2024-서울강남-00123")).toBe(true);
  });

  it("rejects malformed values and values over the 40-char contract cap", () => {
    expect(isValidSalesRegNo("2024/seoul/123")).toBe(false);
    expect(isValidSalesRegNo(`2024-${"가".repeat(30)}-00123`)).toBe(false);
  });
});
