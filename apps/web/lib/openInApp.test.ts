import { describe, expect, it } from "vitest";
import { OPEN_APP_SNOOZE_MS, isOpenAppSnoozed, parseDismissStamp } from "./openInApp";

describe("isOpenAppSnoozed", () => {
  const now = 1_000_000_000_000;

  it("shows the banner when never dismissed", () => {
    expect(isOpenAppSnoozed(null, now)).toBe(false);
  });

  it("hides the banner for 7 days after dismissal", () => {
    expect(isOpenAppSnoozed(now - (OPEN_APP_SNOOZE_MS - 1), now)).toBe(true);
    expect(isOpenAppSnoozed(now - OPEN_APP_SNOOZE_MS, now)).toBe(false);
  });
});

describe("parseDismissStamp", () => {
  it("treats missing or garbage stamps as never dismissed", () => {
    expect(parseDismissStamp(null)).toBeNull();
    expect(parseDismissStamp("not-a-number")).toBeNull();
    expect(parseDismissStamp("1700000000000")).toBe(1700000000000);
  });
});
