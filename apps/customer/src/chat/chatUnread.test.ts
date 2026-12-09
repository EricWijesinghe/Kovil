import { describe, expect, it } from "vitest";
import { hasUnreadThread } from "./chatUnread";

describe("hasUnreadThread", () => {
  it("is false when every thread is read or there are none", () => {
    expect(hasUnreadThread([])).toBe(false);
    expect(hasUnreadThread([{ unreadCount: 0 }, { unreadCount: 0 }])).toBe(false);
  });

  it("is true when any thread has an unread message", () => {
    expect(hasUnreadThread([{ unreadCount: 0 }, { unreadCount: 2 }])).toBe(true);
  });
});
