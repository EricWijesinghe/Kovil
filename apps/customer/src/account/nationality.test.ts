import { describe, expect, it } from "vitest";
import { NATIONALITY_CODES, nationalityLabel } from "./nationality";

describe("nationality codes", () => {
  it("lists unique ISO alpha-2 codes", () => {
    expect(new Set(NATIONALITY_CODES).size).toBe(NATIONALITY_CODES.length);
    for (const code of NATIONALITY_CODES) expect(code).toMatch(/^[A-Z]{2}$/);
  });

  it("labels a code with its country name and falls back to the code", () => {
    expect(nationalityLabel("VN", "en")).toMatch(/Vietnam/);
    expect(nationalityLabel("ZZ", "en")).toBe("ZZ");
  });
});
