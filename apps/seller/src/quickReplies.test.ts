import { describe, expect, it } from "vitest";
import { chipLabel, insertReply, newReplyError, QUICK_REPLY_MAX } from "./quickReplyRules";

describe("quick replies", () => {
  it("labels chips with a short first line", () => {
    expect(chipLabel("재입고 일정 안내")).toBe("재입고 일정 안내");
    expect(chipLabel("블랙은 12월 12일 재입고 예정이에요. 감사합니다")).toBe("블랙은 12월 12일 재입…");
    expect(chipLabel("첫 줄\n둘째 줄")).toBe("첫 줄");
  });

  it("appends a reply to the draft on a new line", () => {
    expect(insertReply("", "발송은 내일이에요")).toBe("발송은 내일이에요");
    expect(insertReply("안녕하세요! ", "발송은 내일이에요")).toBe("안녕하세요!\n발송은 내일이에요");
  });

  it("validates new replies against the server limits", () => {
    expect(newReplyError("  ", 0)).toBe("empty");
    expect(newReplyError("가".repeat(501), 0)).toBe("tooLong");
    expect(newReplyError("ok", QUICK_REPLY_MAX)).toBe("full");
    expect(newReplyError("ok", 3)).toBeNull();
  });
});
