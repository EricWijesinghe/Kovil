import { describe, expect, it } from "vitest";
import { hasLoss, pendingRequired, requiredDocumentIds, webPageFor } from "./privacyModel";
import type { ConsentStatus, DeletionBlockers } from "./privacyApi";

const status: ConsentStatus = {
  reconsentRequired: true,
  breachRunbookUrl: "https://example.invalid/runbook",
  documents: [
    { documentId: "t", kind: "TERMS", version: "1.1", required: true, accepted: true },
    { documentId: "p", kind: "PRIVACY_POLICY", version: "2.0", required: true, accepted: false },
    { documentId: "m", kind: "MARKETING", version: "1.0", required: false, accepted: false },
  ],
};

describe("privacy model", () => {
  it("lists every required document id for the acceptance call", () => {
    expect(requiredDocumentIds(status)).toEqual(["t", "p"]);
  });

  it("returns only required documents not yet accepted", () => {
    expect(pendingRequired(status).map((d) => d.documentId)).toEqual(["p"]);
  });

  it("maps only terms and privacy to web pages", () => {
    expect(webPageFor("TERMS")).toBe("terms");
    expect(webPageFor("PRIVACY_POLICY")).toBe("privacy");
    expect(webPageFor("MARKETING")).toBeNull();
  });
});

describe("hasLoss", () => {
  const base: DeletionBlockers = {
    openOrders: 0, openClaims: 0, pointsBalance: 0, couponCount: 0, expiringPoints: 0, expiringCoupons: 0, blocked: false,
  };

  it("is false when there are no points and no coupons", () => {
    expect(hasLoss(base)).toBe(false);
  });

  it("is true when points or coupons would be forfeited", () => {
    expect(hasLoss({ ...base, pointsBalance: 120 })).toBe(true);
    expect(hasLoss({ ...base, couponCount: 1 })).toBe(true);
  });
});
