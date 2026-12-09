import { describe, expect, it } from "vitest";
import { canPublishNotice, MAX_NOTICE_BODY, PREVIEW_LOCALES } from "./noticeRules";

describe("canPublishNotice", () => {
  it("needs a non-blank title and body", () => {
    expect(canPublishNotice("", "Body")).toBe(false);
    expect(canPublishNotice("Title", "  ")).toBe(false);
    expect(canPublishNotice("Title", "Body")).toBe(true);
  });

  it("enforces the body limit", () => {
    expect(canPublishNotice("Title", "x".repeat(MAX_NOTICE_BODY + 1))).toBe(false);
  });
});

describe("PREVIEW_LOCALES", () => {
  it("only enables English until the translation API grows more locales", () => {
    expect(PREVIEW_LOCALES.filter((l) => l.available).map((l) => l.code)).toEqual(["en"]);
  });
});
