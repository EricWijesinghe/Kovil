import { canSubmitReveal, memberNumber, revealReasonOf } from "./revealRules";

describe("reveal rules", () => {
  it("needs a purpose and a non-blank reason", () => {
    expect(canSubmitReveal(null, "x")).toBe(false);
    expect(canSubmitReveal("OTHER", "   ")).toBe(false);
    expect(canSubmitReveal("OTHER", " ok ")).toBe(true);
  });

  it("reads the reason out of the audit after-state", () => {
    expect(revealReasonOf({ purpose: "PAYMENT_REFUND", reason: "refund check" })).toBe("refund check");
    expect(revealReasonOf(null)).toBe("");
    expect(revealReasonOf({ reason: 3 })).toBe("");
  });

  it("shows the first block of the member id", () => {
    expect(memberNumber("0190a000-0000-7000-8000-000000000101")).toBe("0190a000");
  });
});
