import { describe, expect, it } from "vitest";
import type { ReportedPost } from "../api/community";
import { canDelete, canHide } from "./communityRules";

const post = (status: ReportedPost["status"]): ReportedPost => ({
  id: "p1",
  kind: "QUESTION",
  body: "hello",
  authorId: "a1",
  status,
  reportCount: 3,
  createdAt: "2026-12-09T00:00:00Z",
});

describe("community moderation rules", () => {
  it("hides only visible posts", () => {
    expect(canHide(post("VISIBLE"))).toBe(true);
    expect(canHide(post("HIDDEN"))).toBe(false);
    expect(canHide(post("DELETED"))).toBe(false);
  });

  it("deletes any post that is not already deleted", () => {
    expect(canDelete(post("VISIBLE"))).toBe(true);
    expect(canDelete(post("HIDDEN"))).toBe(true);
    expect(canDelete(post("DELETED"))).toBe(false);
  });
});
