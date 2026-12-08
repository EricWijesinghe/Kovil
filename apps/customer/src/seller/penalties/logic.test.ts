import { describe, expect, it } from "vitest";
import { bannerFor } from "./logic";
import type { PenaltyStatus } from "./penaltyApi";

const base: PenaltyStatus = {
  restricted: false,
  restrictedUntil: null,
  warningsTowardNext: 0,
  threshold: 3,
  warnings: [],
};

describe("bannerFor", () => {
  it("shows nothing without warnings", () => {
    expect(bannerFor(base)).toEqual({ kind: "none" });
  });

  it("shows warning count below the restriction", () => {
    const status: PenaltyStatus = {
      ...base,
      warnings: [{ kind: "RESPONSE_DELAY", issuedAt: "2026-01-01T00:00:00Z" }],
    };
    expect(bannerFor(status)).toEqual({ kind: "warning", count: 1, threshold: 3 });
  });

  it("prefers the restriction when active", () => {
    const status: PenaltyStatus = {
      ...base,
      restricted: true,
      restrictedUntil: "2026-01-15T00:00:00Z",
    };
    expect(bannerFor(status)).toEqual({ kind: "restricted", until: "2026-01-15T00:00:00Z" });
  });
});
