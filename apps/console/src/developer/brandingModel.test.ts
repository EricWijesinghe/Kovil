import { describe, expect, it } from "vitest";
import { BRAND_KEYS, BRAND_SECTIONS, changedValues, draftErrors, draftFrom, logoFileError, validateBrandField } from "./brandingModel";

const field = (key: string) => BRAND_SECTIONS.flatMap((s) => s.fields).find((f) => f.key === key)!;

describe("branding model", () => {
  it("accepts only public https links", () => {
    const f = field("brand.social.instagram");
    expect(validateBrandField(f, "")).toBeNull();
    expect(validateBrandField(f, "https://instagram.com/kovil")).toBeNull();
    expect(validateBrandField(f, "http://instagram.com/kovil")).toBe("dev.brand.err.url");
    expect(validateBrandField(f, "javascript:alert(1)")).toBe("dev.brand.err.url");
    expect(validateBrandField(f, "https://user@evil.example")).toBe("dev.brand.err.url");
    expect(validateBrandField(f, "https://127.0.0.1/x")).toBe("dev.brand.err.url");
  });

  it("requires the app name and valid colors and business number", () => {
    expect(validateBrandField(field("store.name"), " ")).toBe("dev.brand.err.required");
    expect(validateBrandField(field("brand.primary_color"), "#12345")).toBe("dev.brand.err.color");
    expect(validateBrandField(field("legal.business_reg_no"), "123-45-67890")).toBeNull();
    expect(validateBrandField(field("legal.business_reg_no"), "1234567890")).toBe("dev.brand.err.bizno");
  });

  it("sends only changed, trimmed values", () => {
    const initial = draftFrom({ "store.name": "KOVIL", "brand.primary_color": "#5B3FD6", "brand.action_color": "#FFB547" });
    const draft = { ...initial, "store.name": " 코빌 ", "legal.terms_url": "https://kovil.example/terms" };

    expect(changedValues(initial, draft)).toEqual({ "store.name": "코빌", "legal.terms_url": "https://kovil.example/terms" });
    expect(draftErrors(draft)).toEqual({});
  });

  it("drafts every key, including the logo id", () => {
    expect(Object.keys(draftFrom({}))).toEqual([...BRAND_KEYS]);
    expect(draftFrom({ "store.name": 5 })["store.name"]).toBe("");
  });

  it("checks the logo file type and size", () => {
    expect(logoFileError({ type: "image/png", size: 1000 })).toBeNull();
    expect(logoFileError({ type: "image/svg+xml", size: 1000 })).toBe("dev.brand.err.logoType");
    expect(logoFileError({ type: "image/png", size: 11 * 1024 * 1024 })).toBe("dev.brand.err.logoSize");
  });
});
