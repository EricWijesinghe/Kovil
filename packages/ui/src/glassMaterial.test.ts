import { describe, expect, it } from "vitest";
import { GLASS_LAYER, splitGlassStyle, SOLID_GLASS, blurIntensity, effectiveBlur, glassFill, glassTier, liquidStyleFor, materialFor, solidFill } from "./glassMaterial";

describe("effectiveBlur", () => {
  it("keeps the per-material blur when transparency is allowed", () => {
    expect(effectiveBlur(40, "thick", false)).toBe(blurIntensity(40, "thick"));
  });

  it("removes blur entirely under Reduce Transparency", () => {
    expect(effectiveBlur(40, "thick", true)).toBe(0);
    expect(effectiveBlur(40, "thin", true)).toBe(0);
  });
});

describe("materialFor", () => {
  it("maps legacy strong flag to thick and default to regular", () => {
    expect(materialFor(undefined, true)).toBe("thick");
    expect(materialFor(undefined, undefined)).toBe("regular");
  });

  it("prefers an explicit material over the legacy flag", () => {
    expect(materialFor("thin", true)).toBe("thin");
  });
});

describe("liquidStyleFor", () => {
  it("uses the heavier regular liquid style only for thick", () => {
    expect(liquidStyleFor("thick")).toBe("regular");
    expect(liquidStyleFor("regular")).toBe("clear");
    expect(liquidStyleFor("thin")).toBe("clear");
  });
});

describe("blurIntensity", () => {
  it("scales the base intensity per material", () => {
    expect(blurIntensity(40, "regular")).toBe(40);
    expect(blurIntensity(40, "thin")).toBe(24);
    expect(blurIntensity(40, "thick")).toBe(50);
  });
});

describe("glassFill", () => {
  it("returns the neutral material fill without a tint", () => {
    expect(glassFill("regular")).toBe("rgba(255,255,255,0.32)");
  });

  it("appends an alpha byte to a tint", () => {
    expect(glassFill("thick", "#FFB547")).toBe("#FFB5472E");
  });

  it("rejects malformed tints", () => {
    expect(() => glassFill("thin", "saffron")).toThrow(TypeError);
    expect(() => glassFill("thin", "#FFF")).toThrow(TypeError);
  });
});

describe("solidFill", () => {
  it("falls back to the legacy solid colour without a tint", () => {
    expect(solidFill()).toBe(SOLID_GLASS);
  });

  it("keeps the tint opaque under Reduce Transparency", () => {
    expect(solidFill("#19D3C5")).toBe("#19D3C5");
  });

  it("rejects malformed tints", () => {
    expect(() => solidFill("#19D3C5FF")).toThrow(TypeError);
  });
});

describe("GLASS_LAYER", () => {
  it("paints children above the blur and sheen layers", () => {
    expect(GLASS_LAYER.content).toBeGreaterThan(GLASS_LAYER.back);
  });
});

describe("splitGlassStyle", () => {
  it("moves padding and flex layout to the content layer and keeps paint on the surface", () => {
    const { surface, content } = splitGlassStyle({ width: 56, padding: 8, flexDirection: "row", backgroundColor: "#fff" });
    expect(content).toEqual({ padding: 8, flexDirection: "row" });
    expect(surface).toEqual({ width: 56, backgroundColor: "#fff" });
  });
});

describe("glassTier", () => {
  it("falls back to solid under Reduce Transparency, whatever the platform offers", () => {
    expect(glassTier(true, true)).toBe("solid");
    expect(glassTier(true, false)).toBe("solid");
  });

  it("picks liquid glass when available, else expo-blur", () => {
    expect(glassTier(false, true)).toBe("liquid");
    expect(glassTier(false, false)).toBe("blur");
  });
});
