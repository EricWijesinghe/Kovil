import { describe, expect, it } from "vitest";
import { commentNotice, formatPoints, MAX_OOTD_TAGS, ootdBlocker, toggleTag } from "./ootdRules";

describe("formatPoints", () => {
  it("groups thousands and appends the P unit", () => {
    expect(formatPoints(1000)).toBe("1,000P");
    expect(formatPoints(10)).toBe("10P");
  });
});

describe("commentNotice", () => {
  it("shows points with today's total against the daily cap when a reward was granted", () => {
    expect(commentNotice({ pointsEarned: 10, pointsToday: 30, dailyCapPoints: 100 })).toEqual({
      key: "community.comment.earned",
      params: { points: "10P", today: "30P", cap: "100P" },
    });
  });
  it("tells the member the comment posted without points once the cap is hit", () => {
    expect(commentNotice({ pointsEarned: 0, pointsToday: 100, dailyCapPoints: 100 })).toEqual({
      key: "community.comment.capped",
      params: { cap: "100P" },
    });
  });
  it("shows a plain confirmation on the author's own post, where no points apply", () => {
    expect(commentNotice({ pointsEarned: 0, pointsToday: 0, dailyCapPoints: 0 }).key).toBe("community.comment.posted");
  });
});

describe("ootdBlocker", () => {
  it("blocks an OOTD without a photo and names the copy key", () => {
    expect(ootdBlocker("OOTD", null)).toBe("community.write.photoRequired");
  });
  it("lets an OOTD with a photo through and never asks a question for one", () => {
    expect(ootdBlocker("OOTD", "media-1")).toBeNull();
    expect(ootdBlocker("QUESTION", null)).toBeNull();
  });
});

describe("toggleTag", () => {
  it("adds then removes the same product", () => {
    const added = toggleTag([], "p1");
    expect(added).toEqual({ ok: true, tags: ["p1"] });
    expect(toggleTag(["p1"], "p1")).toEqual({ ok: true, tags: [] });
  });
  it("refuses a tag beyond the limit", () => {
    const full = Array.from({ length: MAX_OOTD_TAGS }, (_, i) => `p${i}`);
    expect(toggleTag(full, "extra")).toEqual({ ok: false });
  });
});
