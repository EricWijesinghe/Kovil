import { describe, expect, it } from "vitest";
import { DEFAULT_DISPLAY_PREFS, parseDisplayPrefs } from "./displayPrefs";

describe("parseDisplayPrefs", () => {
  it("returns defaults when nothing is stored", () => {
    expect(parseDisplayPrefs(null)).toEqual(DEFAULT_DISPLAY_PREFS);
  });

  it("keeps valid stored values", () => {
    expect(parseDisplayPrefs('{"showUsd":true,"sizeSystem":"IN"}')).toEqual({ showUsd: true, sizeSystem: "IN" });
  });

  it("falls back per field on bad values and corrupt JSON", () => {
    expect(parseDisplayPrefs('{"showUsd":"yes","sizeSystem":"EU"}')).toEqual(DEFAULT_DISPLAY_PREFS);
    expect(parseDisplayPrefs("{not json")).toEqual(DEFAULT_DISPLAY_PREFS);
  });
});
