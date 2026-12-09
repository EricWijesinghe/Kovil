import { describe, expect, it } from "vitest";
import { commentPointsKey, formatPoints, MAX_OOTD_TAGS, toggleTag } from "./ootdRules";

describe("formatPoints", () => {
  it("groups thousands and appends the P unit", () => {
    expect(formatPoints(1000)).toBe("1,000P");
    expect(formatPoints(10)).toBe("10P");
  });
});

describe("commentPointsKey", () => {
  it("shows the points line when a reward was granted", () => {
    expect(commentPointsKey(10)).toBe("community.comment.earned");
  });
  it("tells the member the comment posted without points at the daily cap", () => {
    expect(commentPointsKey(0)).toBe("community.comment.noPoints");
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
