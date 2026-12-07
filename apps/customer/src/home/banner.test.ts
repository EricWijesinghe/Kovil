import { describe, expect, it } from "vitest";
import { safeHttpsUrl, toBanner } from "./banner";

const base = { serveId: "s1", kind: "BLOCK", variant: "a", payload: { headline: "Sale", cta: "Shop", imageUrl: "https://cdn.example/a.jpg", ctaUrl: "https://shop.example/x" } };

describe("toBanner", () => {
  it("maps a BLOCK creative", () => {
    expect(toBanner(base)).toEqual({ serveId: "s1", headline: "Sale", cta: "Shop", imageUrl: "https://cdn.example/a.jpg", ctaUrl: "https://shop.example/x" });
  });
  it("returns null for no content (204) and non-BLOCK kinds", () => {
    expect(toBanner(undefined)).toBeNull();
    expect(toBanner({ ...base, kind: "HTML" })).toBeNull();
  });
  it("returns null when headline is missing or blank", () => {
    expect(toBanner({ ...base, payload: { headline: "  " } })).toBeNull();
  });
  it("drops non-https image and click urls", () => {
    const b = toBanner({ ...base, payload: { headline: "Sale", imageUrl: "http://x/a.jpg", ctaUrl: "javascript:alert(1)" } });
    expect(b?.imageUrl).toBeNull();
    expect(b?.ctaUrl).toBeNull();
  });
});

describe("safeHttpsUrl", () => {
  it("rejects malformed and non-string input", () => {
    expect(safeHttpsUrl("not a url")).toBeNull();
    expect(safeHttpsUrl(42)).toBeNull();
  });
});
