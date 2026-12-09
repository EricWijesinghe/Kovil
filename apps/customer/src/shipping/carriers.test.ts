import { describe, expect, it } from "vitest";
import { CARRIER_KO, carrierKo, carrierName } from "./carriers";

describe("carrier names", () => {
  it("resolves the English name from the carrier key", () => {
    const t = (key: string) => (key === "notify.tracking.carrier.CJ_LOGISTICS" ? "CJ Logistics" : key);
    expect(carrierName("CJ_LOGISTICS", t)).toBe("CJ Logistics");
  });

  it("falls back to the raw code when the key is missing", () => {
    const t = (key: string) => key;
    expect(carrierName("NOPE", t)).toBe("NOPE");
  });

  it("gives the Korean name for every carrier the shipping API can return", () => {
    for (const code of ["CJ_LOGISTICS", "HANJIN", "LOTTE", "EPOST", "LOGEN", "KDEXP", "DAESIN", "ILYANG"]) {
      expect(CARRIER_KO[code]).toBeTruthy();
    }
    expect(carrierKo("CJ_LOGISTICS")).toBe("CJ대한통운");
    expect(carrierKo("NOPE")).toBe("");
  });
});
