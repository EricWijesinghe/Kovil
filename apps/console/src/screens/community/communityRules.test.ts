import { describe, expect, it } from "vitest";
import { canPublishSeed, maskMemberId, parseProductIds, splitByStatus } from "./communityRules";
import type { ReportedPost } from "../../api/community";

const ID = "0190a000-0000-7000-8000-00000000abcd";

const post = (status: ReportedPost["status"]): ReportedPost => ({
  postId: ID,
  kind: "OOTD",
  status,
  reportCount: 1,
  bodyPreview: "x",
  authorId: ID,
  createdAt: "2026-12-08T00:00:00Z",
});

describe("community rules", () => {
  it("splits reported (visible) from hidden posts", () => {
    const groups = splitByStatus([post("VISIBLE"), post("HIDDEN"), post("VISIBLE")]);
    expect(groups.reports).toHaveLength(2);
    expect(groups.hidden).toHaveLength(1);
  });

  it("masks member ids to the last four characters", () => {
    expect(maskMemberId(ID)).toBe("M-…abcd");
  });

  it("accepts only comma-separated product ids", () => {
    expect(parseProductIds(`${ID}, ${ID}`)).toEqual([ID, ID]);
    expect(parseProductIds("")).toEqual([]);
    expect(parseProductIds("P-10231")).toBeNull();
  });

  it("requires a body and valid product ids to publish", () => {
    expect(canPublishSeed("  ", [])).toBe(false);
    expect(canPublishSeed("hi", null)).toBe(false);
    expect(canPublishSeed("hi", [])).toBe(true);
  });
});
