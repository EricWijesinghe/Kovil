import { isValidNotice, NOTICE_BODY_MAX, NOTICE_TITLE_MAX } from "./noticeRules";

describe("notice draft rules", () => {
  it("requires a title and body within the server limits", () => {
    expect(isValidNotice("Lunar holiday", "Shipping pauses Jan 27-30")).toBe(true);
    expect(isValidNotice("  ", "body")).toBe(false);
    expect(isValidNotice("title", "")).toBe(false);
    expect(isValidNotice("a".repeat(NOTICE_TITLE_MAX + 1), "body")).toBe(false);
    expect(isValidNotice("title", "b".repeat(NOTICE_BODY_MAX + 1))).toBe(false);
  });
});
