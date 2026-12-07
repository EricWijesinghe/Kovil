import { describe, expect, it } from "vitest";
import { themeSaveAllowed, themeBadges } from "../../screens/ThemePreview";

describe("theme save gate", () => {
  it("rejects the shipped default primary (about 3.57:1 on white)", () => {
    expect(themeSaveAllowed("#8B70FF", "#FFB547")).toBe(false);
  });

  it("allows a dark primary that clears 4.5:1 on white and white on it", () => {
    expect(themeSaveAllowed("#1F3A8A", "#FFFFFF")).toBe(true);
  });

  it("refuses a malformed colour", () => {
    const badges = themeBadges("nope", "#FFFFFF");
    expect(badges.every((b) => !b.pass)).toBe(true);
  });
});
