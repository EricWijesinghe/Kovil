import { describe, expect, it } from "vitest";
import { toSafeBlock, toSafeBlocks } from "./safe-body";

describe("safe-body", () => {
  it("keeps known blocks and drops unknown types", () => {
    const body = {
      blocks: [
        { type: "heading", text: "Hi" },
        { type: "script", text: "alert(1)" },
        { type: "paragraph", text: "<img src=x onerror=alert(1)>" },
      ],
    };
    expect(toSafeBlocks(body)).toEqual([
      { type: "heading", text: "Hi" },
      { type: "paragraph", text: "<img src=x onerror=alert(1)>" },
    ]);
  });

  it("rejects non-https image sources", () => {
    expect(toSafeBlock({ type: "image", src: "javascript:alert(1)", alt: "x" })).toBeNull();
    expect(toSafeBlock({ type: "image", src: "http://cdn.example/a.png", alt: "x" })).toBeNull();
    expect(toSafeBlock({ type: "image", src: "https://cdn.example/a.png", alt: "x" })).toEqual({
      type: "image",
      src: "https://cdn.example/a.png",
      alt: "x",
    });
  });

  it("returns no blocks for malformed bodies", () => {
    expect(toSafeBlocks(null)).toEqual([]);
    expect(toSafeBlocks({ blocks: "nope" })).toEqual([]);
    expect(toSafeBlock({ type: "heading", text: 3 })).toBeNull();
  });
});
