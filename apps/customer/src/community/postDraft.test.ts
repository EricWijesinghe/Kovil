import { describe, expect, it } from "vitest";
import { MAX_POST_CHARS, validateBody } from "./postDraft";

describe("validateBody", () => {
  it("rejects blank bodies after trimming", () => {
    expect(validateBody("   ")).toEqual({ ok: false, errorKey: "community.err.empty" });
  });

  it("rejects bodies over the limit", () => {
    expect(validateBody("a".repeat(MAX_POST_CHARS + 1))).toEqual({ ok: false, errorKey: "community.err.tooLong" });
  });

  it("uses a custom limit for comments", () => {
    expect(validateBody("abcd", 3)).toEqual({ ok: false, errorKey: "community.err.tooLong" });
  });

  it("returns the trimmed body when valid", () => {
    expect(validateBody("  nice fit  ")).toEqual({ ok: true, body: "nice fit" });
  });
});
