import { describe, expect, it } from "vitest";
import type { Consent } from "../api/commerceTypes";
import { FALLBACK_MARKETING_VERSION, latestMarketingConsent, marketingStamp, noticeVersion, toggleChannel, topicPatch } from "./prefs";

const marketing = (grantedAt: string, extra: Partial<Consent> = {}): Consent => ({
  kind: "MARKETING", version: "2.0", grantedAt, ...extra,
});

describe("toggleChannel", () => {
  it("returns a new map and leaves the input untouched", () => {
    const before = { push: true, sms: false };
    const after = toggleChannel(before, "sms", true);
    expect(after).toEqual({ push: true, sms: true });
    expect(before).toEqual({ push: true, sms: false });
  });
});

describe("latestMarketingConsent", () => {
  it("picks the newest MARKETING record and ignores other kinds", () => {
    const items: Consent[] = [
      marketing("2026-01-01T00:00:00Z", { version: "1.0" }),
      { kind: "TERMS", version: "9", grantedAt: "2026-06-01T00:00:00Z" },
      marketing("2026-03-01T00:00:00Z", { version: "2.0" }),
    ];
    expect(latestMarketingConsent(items)?.version).toBe("2.0");
  });
  it("is undefined without MARKETING records", () => {
    expect(latestMarketingConsent([])).toBeUndefined();
  });
});

describe("noticeVersion", () => {
  it("uses the latest record version, else the fallback", () => {
    expect(noticeVersion([marketing("2026-03-01T00:00:00Z", { version: "2.0" })])).toBe("2.0");
    expect(noticeVersion([])).toBe(FALLBACK_MARKETING_VERSION);
  });
});

describe("marketingStamp", () => {
  it("shows withdrawal time when withdrawn", () => {
    const c = marketing("2026-01-01T00:00:00Z", { withdrawnAt: "2026-02-01T00:00:00Z" });
    expect(marketingStamp(c)).toEqual({ kind: "withdrawn", at: "2026-02-01T00:00:00Z" });
  });
  it("shows grant time when active, undefined without a record", () => {
    expect(marketingStamp(marketing("2026-01-01T00:00:00Z"))).toEqual({ kind: "granted", at: "2026-01-01T00:00:00Z" });
    expect(marketingStamp(undefined)).toBeUndefined();
  });
});

describe("topicPatch", () => {
  it("sends only the chosen topic flag", () => {
    expect(topicPatch("chat", false)).toEqual({ chatEnabled: false });
    expect(topicPatch("community", true)).toEqual({ communityEnabled: true });
  });
});
