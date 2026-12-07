import { visibleSettings } from "./settingsPolicy";

const SETTINGS = [
  { key: "ui.banner", value: "true", critical: false },
  { key: "payments.kill", value: "false", critical: true },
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
