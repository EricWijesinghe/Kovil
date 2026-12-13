import { describe, expect, it } from "vitest";
import type { PointsHistoryItem } from "../api/points";
import { POINTS_FILTERS, filterHistory, historyLabelKey, matchesFilter } from "./pointsModel";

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

  it("shows restored points as earned and reclaimed (returned) points as used (prototype has no Recovered chip)", () => {
    expect(matchesFilter("RESTORE_SPEND", "EARNED")).toBe(true);
    expect(matchesFilter("REVERSE_EARN", "USED")).toBe(true);
    expect(matchesFilter("REVERSE_EARN", "EARNED")).toBe(false);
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

describe("POINTS_FILTERS", () => {
  it("are the prototype chips All, Earned, Used, Expired", () => {
    expect(POINTS_FILTERS).toEqual(["ALL", "EARNED", "USED", "EXPIRED"]);
  });
});

describe("historyLabelKey", () => {
  it("labels a reclaimed review/OOTD reward as Returned", () => {
    expect(historyLabelKey("REVERSE_EARN")).toBe("points.kind.REVERSE_EARN");
  });
});
