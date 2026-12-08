import { describe, expect, it } from "vitest";
import { MAX_NOTICE_TITLE, validateNotice } from "./noticeRules";

describe("validateNotice", () => {
  it("trims and accepts a title and body", () => {
    expect(validateNotice(" 설 연휴 안내 ", " 1/27~1/30 휴무 ")).toEqual({ ok: true, title: "설 연휴 안내", body: "1/27~1/30 휴무" });
  });
  it("rejects blank or overlong titles", () => {
    expect(validateNotice("  ", "body")).toEqual({ ok: false, error: "title" });
    expect(validateNotice("x".repeat(MAX_NOTICE_TITLE + 1), "body")).toEqual({ ok: false, error: "title" });
  });
  it("rejects blank bodies", () => {
    expect(validateNotice("title", "")).toEqual({ ok: false, error: "body" });
  });
});
