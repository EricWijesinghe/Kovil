import { describe, expect, it } from "vitest";
import type { SanctionView } from "../api/trust";
import type { ReportView } from "../api/trust";
import { actionKindFor, canApproveMedia, canAppeal, canRemoveProduct, canRevealPii, expiryFromDays, groupOpenProductReports, isSanctionExpired, sanctionDraftError, takedownActions } from "./trustRules";

const report = (over: Partial<ReportView>): ReportView => ({
  id: "r1",
  subjectType: "PRODUCT",
  targetPublicId: "p1",
  reason: "COUNTERFEIT",
  status: "OPEN",
  createdAt: "2026-12-08T01:00:00Z",
  ...over,
});

const NOW = Date.parse("2026-12-08T00:00:00Z");

const sanction = (over: Partial<SanctionView>): SanctionView => ({
  id: "s1",
  userId: "u1",
  type: "SUSPEND",
  status: "ACTIVE",
  reason: "spam",
  issuedAt: "2026-12-01T00:00:00Z",
  expiresAt: null,
  appealNote: null,
  ...over,
});

describe("trustRules", () => {
  it("reveals PII only for ADMIN and above", () => {
    expect(canRevealPii("STAFF")).toBe(false);
    expect(canRevealPii("ADMIN")).toBe(true);
    expect(canRevealPii("DEVELOPER")).toBe(true);
  });

  it("treats null expiry as permanent and past expiry as expired", () => {
    expect(isSanctionExpired(sanction({ expiresAt: null }), NOW)).toBe(false);
    expect(isSanctionExpired(sanction({ expiresAt: "2026-12-07T00:00:00Z" }), NOW)).toBe(true);
    expect(isSanctionExpired(sanction({ expiresAt: "2026-12-09T00:00:00Z" }), NOW)).toBe(false);
  });

  it("allows appeal only on an active sanction", () => {
    expect(canAppeal(sanction({ status: "ACTIVE" }))).toBe(true);
    expect(canAppeal(sanction({ status: "APPEALED" }))).toBe(false);
  });

  it("validates sanction drafts in order: reason, date format, future date", () => {
    expect(sanctionDraftError({ reason: "  ", expiresAt: null }, NOW)).toBe("trust.err.reasonRequired");
    expect(sanctionDraftError({ reason: "x", expiresAt: "nope" }, NOW)).toBe("trust.err.dateInvalid");
    expect(sanctionDraftError({ reason: "x", expiresAt: "2026-12-01T00:00:00Z" }, NOW)).toBe("trust.err.dateInPast");
    expect(sanctionDraftError({ reason: "x", expiresAt: null }, NOW)).toBeNull();
  });

  it("approves media only when every variant is EXIF-stripped", () => {
    const variant = { name: "THUMB" as const, url: "u", width: 1, height: 1, exifStripped: true };
    const item = { id: "m", listingId: "l", status: "PENDING" as const, uploadedAt: "", decidedAt: null, variants: [variant] };
    expect(canApproveMedia(item)).toBe(true);
    expect(canApproveMedia({ ...item, variants: [variant, { ...variant, exifStripped: false }] })).toBe(false);
    expect(canApproveMedia({ ...item, variants: [] })).toBe(false);
  });

  it("builds an expiry N days ahead", () => {
    expect(expiryFromDays(7, NOW)).toBe("2026-12-15T00:00:00.000Z");
  });

  it("offers takedown actions by state: reject/remove on RECEIVED, restore on REMOVED", () => {
    expect(takedownActions("RECEIVED")).toEqual(["reject", "remove"]);
    expect(takedownActions("REMOVED")).toEqual(["restore"]);
    expect(takedownActions("RESTORED")).toEqual([]);
  });
});

describe("actionKindFor", () => {
  it("removes the listing for product reports and suspends the account for user reports", () => {
    expect(actionKindFor("PRODUCT")).toBe("LISTING_REMOVAL");
    expect(actionKindFor("USER")).toBe("ACCOUNT_SUSPENSION");
  });

  it("removes a product only with a coded reason and a note", () => {
    expect(canRemoveProduct("", "note")).toBe(false);
    expect(canRemoveProduct("IMAGE_THEFT", "  ")).toBe(false);
    expect(canRemoveProduct("IMAGE_THEFT", "copied")).toBe(true);
  });

  it("groups open product reports per product and skips users and closed reports", () => {
    const groups = groupOpenProductReports([
      report({ id: "a", targetPublicId: "p2", createdAt: "2026-12-08T05:00:00Z" }),
      report({ id: "b", targetPublicId: "p1", createdAt: "2026-12-08T02:00:00Z", reason: "FRAUD" }),
      report({ id: "c", targetPublicId: "p1", createdAt: "2026-12-08T03:00:00Z", reason: "FRAUD" }),
      report({ id: "d", targetPublicId: "p3", status: "DISMISSED" }),
      report({ id: "e", subjectType: "USER", targetPublicId: "u1" }),
    ]);
    expect(groups.map((g) => [g.targetPublicId, g.reportIds, g.firstReportedAt, g.reasons])).toEqual([
      ["p1", ["b", "c"], "2026-12-08T02:00:00Z", ["FRAUD"]],
      ["p2", ["a"], "2026-12-08T05:00:00Z", ["COUNTERFEIT"]],
    ]);
  });
});
