import { describe, expect, it } from "vitest";
import { toServed } from "./ads";

describe("toServed", () => {
  it("accepts an HTML creative", () => {
    expect(toServed({ serveId: "x", kind: "HTML", variant: "v1", payload: { html: "<p>ad</p>" } })).toEqual({
      kind: "HTML",
      html: "<p>ad</p>",
    });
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
