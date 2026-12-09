import { describe, expect, it } from "vitest";
import type { Product } from "../api/types";
import { translationView } from "./translationView";

const base = {
  id: "p1", title: "[en] Wool coat", description: "[en] Warm coat", images: ["https://cdn/t1.jpg"],
  originalTitle: "울 코트", originalDescription: "따뜻한 코트", originalImages: ["https://cdn/o1.jpg"],
  originalAvailable: true,
} as unknown as Product;

describe("translationView", () => {
  it("shows the translated text, images and the Translated chip by default", () => {
    const v = translationView(base, false);
    expect(v).toEqual({ title: "[en] Wool coat", description: "[en] Warm coat", images: ["https://cdn/t1.jpg"], chipKey: "pdp.chip.translated" });
  });

  it("switches text and images to the Korean original and the chip to Original", () => {
    const v = translationView(base, true);
    expect(v.title).toBe("울 코트");
    expect(v.description).toBe("따뜻한 코트");
    expect(v.images).toEqual(["https://cdn/o1.jpg"]);
    expect(v.chipKey).toBe("pdp.chip.original");
  });

  it("hides the chip when no translation exists, and keeps the original text", () => {
    const plain = { ...base, originalAvailable: false, originalTitle: undefined, originalImages: undefined, description: undefined } as unknown as Product;
    const v = translationView(plain, true);
    expect(v.chipKey).toBeNull();
    expect(v.title).toBe("[en] Wool coat");
    expect(v.description).toBe("");
    expect(v.images).toEqual(["https://cdn/t1.jpg"]);
  });
});
