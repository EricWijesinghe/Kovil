import { changedEntries, draftErrors, hasChanges } from "../../framework/draft";
import { SPECS } from "./fixtures";

describe("draft diff", () => {
  it("sends only keys whose draft differs from the effective value", () => {
    const effective = { "t.int": 10, "t.text": "KOVIL" };
    const drafts = { "t.int": 10, "t.text": "Store", "t.enum": "percent" };
    expect(changedEntries(effective, drafts)).toEqual({ "t.text": "Store", "t.enum": "percent" });
    expect(hasChanges(changedEntries(effective, { "t.int": 10 }))).toBe(false);
  });

  it("reports errors only for drafted keys", () => {
    const errors = draftErrors(SPECS, { "t.int": 0 });
    expect(errors).toEqual({ "t.int": "cc.err.min" });
  });
});
