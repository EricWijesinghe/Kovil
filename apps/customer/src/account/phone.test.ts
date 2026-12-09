import { describe, expect, it } from "vitest";
import { displayPhone, toE164 } from "./phone";

describe("toE164", () => {
  it("converts a Korean mobile number", () => {
    expect(toE164("010-1234-5678")).toBe("+821012345678");
  });

  it("keeps an E.164 number, ignoring spaces and hyphens", () => {
    expect(toE164("+82 10 1234 5678")).toBe("+821012345678");
  });

  it("rejects text and too-short numbers", () => {
    expect(toE164("call me")).toBeNull();
    expect(toE164("010-12")).toBeNull();
    expect(toE164("")).toBeNull();
  });
});

describe("displayPhone", () => {
  it("shows Korean mobile numbers in national form", () => {
    expect(displayPhone("+821012345678")).toBe("010-1234-5678");
  });

  it("leaves other numbers as stored", () => {
    expect(displayPhone("+14155550123")).toBe("+14155550123");
    expect(displayPhone(null)).toBe("");
  });
});
