import { describe, expect, it } from "vitest";
import type { PointsHistoryItem } from "../api/points";
import { expiringSoonNotice, filterHistory, matchesFilter } from "./pointsModel";

const row = (id: string, kind: PointsHistoryItem["kind"]): PointsHistoryItem => ({
  id, kind, points: 100, createdAt: "2026-01-01T00:00:00Z",
});

describe("matchesFilter", () => {
  it("counts every EARN kind as earned, including activity rewards", () => {
    expect(matchesFilter("EARN_REVIEW", "EARNED")).toBe(true);
    expect(matchesFilter("EARN_OOTD", "EARNED")).toBe(true);
    expect(matchesFilter("EARN_COMMENT", "EARNED")).toBe(true);
    expect(matchesFilter("SPEND_CHECKOUT", "EARNED")).toBe(false);
  });

  it("maps used and expired to their single kinds", () => {
    expect(matchesFilter("SPEND_CHECKOUT", "USED")).toBe(true);
    expect(matchesFilter("EXPIRE", "EXPIRED")).toBe(true);
    expect(matchesFilter("EARN_CHECKIN", "USED")).toBe(false);
  });

  it("passes everything under ALL", () => {
    expect(matchesFilter("EXPIRE", "ALL")).toBe(true);
  });
});

describe("filterHistory", () => {
  it("keeps only the rows the filter selects, in order", () => {
    const items = [row("a", "EARN_REVIEW"), row("b", "SPEND_CHECKOUT"), row("c", "EARN_CHECKIN")];
    expect(filterHistory(items, "EARNED").map((i) => i.id)).toEqual(["a", "c"]);
    expect(filterHistory(items, "USED").map((i) => i.id)).toEqual(["b"]);
  });
});

describe("expiringSoonNotice", () => {
  it("returns the expiring amount and earliest expiry when lots end inside the window", () => {
    const notice = expiringSoonNotice({ expiringSoonPoints: 300, nextExpiryAt: "2027-01-03T00:00:00Z" });
    expect(notice?.points).toBe(300);
    expect(notice?.expiresAt.toISOString()).toBe("2027-01-03T00:00:00.000Z");
  });

  it("returns null when nothing expires in the window", () => {
    expect(expiringSoonNotice({ expiringSoonPoints: 0, nextExpiryAt: null })).toBeNull();
    expect(expiringSoonNotice({ expiringSoonPoints: 50, nextExpiryAt: null })).toBeNull();
  });
});
