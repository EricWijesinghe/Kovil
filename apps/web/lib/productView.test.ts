import { describe, expect, it } from "vitest";
import { productView } from "./productView";

const translated = {
  title: "[en] Wool coat", images: ["https://cdn/t1.jpg"],
  originalTitle: "울 코트", originalImages: ["https://cdn/o1.jpg"], originalAvailable: true,
};

describe("productView", () => {
  it("shows the translated copy by default with the chip", () => {
    expect(productView(translated, undefined)).toEqual({ title: "[en] Wool coat", images: ["https://cdn/t1.jpg"], showChip: true, showOriginal: false });
  });

  it("shows the Korean original when view=original", () => {
    expect(productView(translated, "original")).toEqual({ title: "울 코트", images: ["https://cdn/o1.jpg"], showChip: true, showOriginal: true });
  });

  it("ignores view=original when no translation exists", () => {
    const plain = { title: "울 코트", images: ["https://cdn/o1.jpg"], originalAvailable: false };
    expect(productView(plain, "original")).toEqual({ title: "울 코트", images: ["https://cdn/o1.jpg"], showChip: false, showOriginal: false });
  });
});
