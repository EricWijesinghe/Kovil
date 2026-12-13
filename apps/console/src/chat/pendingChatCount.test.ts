import { describe, expect, it } from "vitest";
import { pendingChatCount } from "./pendingChatCount";

describe("pendingChatCount", () => {
  it("adds overdue chats and help requests once both lists are loaded", () => {
    expect(pendingChatCount([1, 2], [3])).toBe(3);
    expect(pendingChatCount([], [])).toBe(0);
  });

  it("has no number while either list is missing, so the badge never guesses", () => {
    expect(pendingChatCount(undefined, [1])).toBeUndefined();
    expect(pendingChatCount([1], undefined)).toBeUndefined();
  });
});
