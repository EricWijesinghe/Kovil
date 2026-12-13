import { describe, expect, it, vi } from "vitest";

vi.mock("../api/instance", () => ({ env: { apiBase: "https://api.test" }, client: {} }));

const { pendingChatCount } = await import("./pendingChatCount");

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
