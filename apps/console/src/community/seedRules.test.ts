import { isValidSeedBody, parseProductIds, SEED_BODY_MAX } from "./seedRules";

const A = "0190a000-0000-7000-8000-000000000001";
const B = "0190a000-0000-7000-8000-000000000002";

describe("seed post rules", () => {
  it("accepts non-blank text up to the server limit", () => {
    expect(isValidSeedBody("How to layer")).toBe(true);
    expect(isValidSeedBody("   ")).toBe(false);
    expect(isValidSeedBody("x".repeat(SEED_BODY_MAX + 1))).toBe(false);
  });

  it("parses comma separated product ids and ignores empty entries", () => {
    expect(parseProductIds("")).toEqual([]);
    expect(parseProductIds(` ${A} ,, ${B} `)).toEqual([A, B]);
  });

  it("rejects non-UUID entries and more than five tags", () => {
    expect(parseProductIds("P-10231")).toBeNull();
    expect(parseProductIds([A, B, A, B, A, B].join(","))).toBeNull();
  });
});
