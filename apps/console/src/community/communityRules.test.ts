import { canRemove, canRestore } from "./communityRules";

describe("community moderation rules", () => {
  it("restores only hidden posts", () => {
    expect(canRestore("HIDDEN")).toBe(true);
    expect(canRestore("VISIBLE")).toBe(false);
    expect(canRestore("DELETED")).toBe(false);
  });

  it("removes visible and hidden posts but not deleted ones", () => {
    expect(canRemove("VISIBLE")).toBe(true);
    expect(canRemove("HIDDEN")).toBe(true);
    expect(canRemove("DELETED")).toBe(false);
  });
});
