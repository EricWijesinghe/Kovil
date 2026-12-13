import { describe, expect, it } from "vitest";
import { otherSellerLocale, parseAppMode, parseSellerLocale, startMode } from "./modeStore";

describe("parseSellerLocale", () => {
  it("defaults to Korean when nothing or something unsupported is stored", () => {
    expect(parseSellerLocale(null)).toBe("ko");
    expect(parseSellerLocale("ja")).toBe("ko");
    expect(parseSellerLocale("")).toBe("ko");
  });

  it("keeps a stored Korean or English choice", () => {
    expect(parseSellerLocale("en")).toBe("en");
    expect(parseSellerLocale("ko")).toBe("ko");
  });
});

describe("otherSellerLocale", () => {
  it("toggles between Korean and English", () => {
    expect(otherSellerLocale("ko")).toBe("en");
    expect(otherSellerLocale("en")).toBe("ko");
  });
});

describe("parseAppMode", () => {
  it("is shop unless seller was stored", () => {
    expect(parseAppMode(null)).toBe("shop");
    expect(parseAppMode("admin")).toBe("shop");
    expect(parseAppMode("seller")).toBe("seller");
  });
});

describe("startMode", () => {
  it("reopens seller mode only for an account that still has the SELLER role", () => {
    expect(startMode("seller", true)).toBe("seller");
    expect(startMode("seller", false)).toBe("shop");
    expect(startMode("shop", true)).toBe("shop");
  });
});
