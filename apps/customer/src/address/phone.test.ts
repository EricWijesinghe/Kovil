import { describe, expect, it } from "vitest";
import { isForeignPhone, toE164 } from "./phone";

describe("toE164", () => {
  it("joins the dial code and drops the Korean trunk 0", () => {
    expect(toE164("+82", "010-1234-5678")).toBe("+821012345678");
  });

  it("keeps foreign national digits and lets a typed + win", () => {
    expect(toE164("+1", "415 555 0100")).toBe("+14155550100");
    expect(toE164("+82", "+1 415 555 0100")).toBe("+14155550100");
  });
});

describe("isForeignPhone", () => {
  it("flags non-Korean numbers only", () => {
    expect(isForeignPhone("+14155550100")).toBe(true);
    expect(isForeignPhone("+821012345678")).toBe(false);
    expect(isForeignPhone("")).toBe(false);
  });
});
