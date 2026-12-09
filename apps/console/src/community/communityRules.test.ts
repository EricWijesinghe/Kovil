import { describe, expect, it } from "vitest";
import { canDelete, canHide, canSubmitSanction, COMMUNITY_SANCTION_KINDS } from "./communityRules";

describe("community moderation rules", () => {
  it("hides only visible posts and deletes any post not yet deleted", () => {
    expect(canHide({ status: "VISIBLE" })).toBe(true);
    expect(canHide({ status: "HIDDEN" })).toBe(false);
    expect(canDelete({ status: "HIDDEN" })).toBe(true);
    expect(canDelete({ status: "DELETED" })).toBe(false);
  });

  it("offers only posting restriction and suspension from the queue", () => {
    expect(COMMUNITY_SANCTION_KINDS).toEqual(["POSTING_RESTRICTION", "ACCOUNT_SUSPENSION"]);
  });

  it("requires a non-blank reason", () => {
    expect(canSubmitSanction("  ")).toBe(false);
    expect(canSubmitSanction("spam links")).toBe(true);
  });
});
