import { describe, expect, it, vi } from "vitest";

vi.mock("react-native", () => ({ I18nManager: { isRTL: false, allowRTL: () => undefined, forceRTL: () => undefined }, Platform: { OS: "ios" } }));

import { BUILTIN, LOADERS } from "./index";
import type { Dict } from "./resolve";
import { translate } from "./resolve";

describe("bundled claim copy (C-58, C-57)", () => {
  it("renders the approved and rejected claim keys in en, not the raw key", () => {
    expect(translate(BUILTIN, "en", "claim.approved.title")).toBe("Seller approved");
    expect(translate(BUILTIN, "en", "claim.rejected.getHelp")).toBe("Get help from Kovil");
    expect(translate(BUILTIN, "en", "claim.exchangeShipped.title")).toBe("Exchange item shipped");
  });

  it("renders the Korean claim keys with their placeholders", async () => {
    // Korean is a lazy chunk (web bundle budget), so it is loaded here rather than read from BUILTIN.
    const ko = { ko: (await LOADERS.ko!()).default as Dict };
    expect(translate(ko, "ko", "claim.help.requested", { date: "2026-12-20" })).toContain("2026-12-20");
    expect(translate(ko, "ko", "claim.approved.fee", { amount: "₩2,500" })).toBe("반송 배송비: ₩2,500");
  });

  it("falls back to en for a locale with no bundled claim copy", () => {
    expect(translate(BUILTIN, "ja", "claim.approved.title")).toBe("Seller approved");
  });
});
