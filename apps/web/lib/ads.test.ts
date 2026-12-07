import { describe, expect, it } from "vitest";
import { creativeFrameSrc, toServed } from "./ads";

describe("toServed", () => {
  it("accepts an HTML creative", () => {
    expect(toServed({ serveId: "0190a1b2-c3d4-7e5f-8a9b-0c1d2e3f4a5b", kind: "HTML", variant: "v1", payload: { html: "<p>ad</p>" } })).toEqual({
      kind: "HTML",
      serveId: "0190a1b2-c3d4-7e5f-8a9b-0c1d2e3f4a5b",
    });
  });

  it("rejects an HTML creative without a serve id", () => {
    expect(toServed({ kind: "HTML", payload: { html: "<p>ad</p>" } })).toBeNull();
  });

  it("accepts a BLOCK creative with an https CTA and drops a bad image URL", () => {
    const served = toServed({
      kind: "BLOCK",
      payload: { headline: "SIM", cta: "Buy", ctaUrl: "https://partner.example/sim", imageUrl: "javascript:1" },
    });
    expect(served).toEqual({ kind: "BLOCK", headline: "SIM", cta: "Buy", ctaUrl: "https://partner.example/sim", imageUrl: null });
  });

  it("rejects a BLOCK with a non-https CTA and unknown kinds", () => {
    expect(toServed({ kind: "BLOCK", payload: { headline: "h", cta: "c", ctaUrl: "http://x.example" } })).toBeNull();
    expect(toServed({ kind: "VIDEO", payload: {} })).toBeNull();
    expect(toServed(null)).toBeNull();
  });
});

describe("creativeFrameSrc", () => {
  it("points at the usercontent origin and fails closed without one", () => {
    expect(creativeFrameSrc("https://ads-usercontent.example", "abc")).toBe("https://ads-usercontent.example/v1/ads/frames/abc");
    expect(creativeFrameSrc("", "abc")).toBeNull();
  });
});
