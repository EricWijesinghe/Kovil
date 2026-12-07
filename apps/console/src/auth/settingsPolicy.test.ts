import { visibleSettings } from "./settingsPolicy";

const SETTINGS = [
  { key: "ui.banner", value: "true", critical: false, updatedAt: "2026-01-01T00:00:00Z" },
  { key: "payments.kill", value: "false", critical: true, updatedAt: "2026-01-01T00:00:00Z" },
];

describe("visibleSettings", () => {
  it("hides critical settings from ADMIN", () => {
    expect(visibleSettings("ADMIN", SETTINGS).map((s) => s.key)).toEqual(["ui.banner"]);
  });

  it("shows everything to DEVELOPER", () => {
    expect(visibleSettings("DEVELOPER", SETTINGS)).toHaveLength(2);
  });

  it("shows nothing to STAFF, who cannot open settings", () => {
    expect(visibleSettings("STAFF", SETTINGS)).toEqual([]);
  });
});
