import { describe, expect, it } from "vitest";
import { postBodyOf } from "./communityView";

describe("postBodyOf", () => {
  const translated = { body: "Great fit", originalBody: "핏이 좋아요" };

  it("shows the translation by default", () => {
    expect(postBodyOf(translated, false)).toBe("Great fit");
  });

  it("switches to the author's original when toggled", () => {
    expect(postBodyOf(translated, true)).toBe("핏이 좋아요");
  });

  it("keeps the only text when nothing was translated", () => {
    expect(postBodyOf({ body: "Hi", originalBody: null }, true)).toBe("Hi");
  });
});
