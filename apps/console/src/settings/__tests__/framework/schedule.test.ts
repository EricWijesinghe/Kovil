import { localToIso, validateApplyAt } from "../../framework/schedule";

const NOW = Date.parse("2026-12-08T00:00:00Z");
const at = (minutes: number) => new Date(NOW + minutes * 60_000).toISOString();

describe("schedule window", () => {
  it("requires at least 5 minutes ahead", () => {
    expect(validateApplyAt(at(4), NOW)).toBe("cc.err.schedule.tooSoon");
    expect(validateApplyAt(at(5), NOW)).toBeNull();
  });

  it("caps at 30 days ahead", () => {
    expect(validateApplyAt(at(30 * 24 * 60 + 1), NOW)).toBe("cc.err.schedule.tooFar");
    expect(validateApplyAt(at(30 * 24 * 60), NOW)).toBeNull();
  });

  it("rejects unparsable input", () => {
    expect(validateApplyAt("not-a-date", NOW)).toBe("cc.err.schedule.invalid");
    expect(localToIso("")).toBeNull();
  });
});
