import { describe, expect, it } from "vitest";
import { sameSelection } from "./methods";

describe("sameSelection", () => {
  it("matches equal methods", () => {
    expect(sameSelection({ method: "CARD" }, { method: "CARD" })).toBe(true);
    expect(sameSelection({ method: "CARD" }, { method: "VIRTUAL_ACCOUNT" })).toBe(false);
  });

  it("distinguishes easy-pay providers", () => {
    const toss = { method: "EASY_PAY", provider: "TOSSPAY" } as const;
    const kakao = { method: "EASY_PAY", provider: "KAKAOPAY" } as const;
    expect(sameSelection(toss, { ...toss })).toBe(true);
    expect(sameSelection(toss, kakao)).toBe(false);
  });
});
