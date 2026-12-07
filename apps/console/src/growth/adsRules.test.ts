import { describe, expect, it } from "vitest";
import { campaignErrors, creativeErrors, creativeHtmlErrors, toCampaignRequest, variantMetrics, type CampaignInput } from "./adsRules";

const BASE: CampaignInput = {
  name: "Autumn",
  ownerType: "STAFF",
  ownerId: "staff-1",
  partnerId: "",
  pricingModel: "CPC",
  bidKrw: 500,
  cpaCapKrw: 0,
  budgetKrw: 100_000,
  startAt: "2026-12-01T00:00:00.000Z",
  endAt: "2026-12-31T00:00:00.000Z",
};

describe("campaignErrors", () => {
  it("passes a valid CPC campaign", () => {
    expect(campaignErrors(BASE)).toEqual([]);
  });

  it("requires partner and CPA cap for CPA pricing", () => {
    expect(campaignErrors({ ...BASE, pricingModel: "CPA" })).toEqual(["gr.err.partner", "gr.err.cpaCap"]);
  });

  it("requires partner id for PARTNER owners", () => {
    expect(campaignErrors({ ...BASE, ownerType: "PARTNER" })).toEqual(["gr.err.partner"]);
  });

  it("rejects end before start and non-positive budget", () => {
    const errs = campaignErrors({ ...BASE, budgetKrw: 0, endAt: BASE.startAt });
    expect(errs).toEqual(["gr.err.budget", "gr.err.schedule"]);
  });
});

describe("creativeHtmlErrors", () => {
  it("passes plain marketing HTML", () => {
    expect(creativeHtmlErrors("<div style='color:red'>Sale</div>")).toEqual([]);
  });

  it("flags scripts, frames, handlers and javascript urls", () => {
    expect(creativeHtmlErrors("<script>x()</script>")).toEqual(["gr.err.htmlScript"]);
    expect(creativeHtmlErrors("<iframe src=x></iframe>")).toEqual(["gr.err.htmlFrame"]);
    expect(creativeHtmlErrors("<img onerror=alert(1)>")).toEqual(["gr.err.htmlHandler"]);
    expect(creativeHtmlErrors("<a href='JavaScript:x'>a</a>")).toEqual(["gr.err.htmlScript"]);
  });

  it("enforces the 200 KB cap in bytes", () => {
    expect(creativeHtmlErrors("a".repeat(204_801))).toEqual(["gr.err.htmlSize"]);
    expect(creativeHtmlErrors("a".repeat(204_800))).toEqual([]);
  });
});

describe("variantMetrics", () => {
  it("derives ratios and returns null for zero denominators", () => {
    const [a, b] = variantMetrics([
      { variant: "A", impressions: 1000, clicks: 50, conversions: 5, spendKrw: 10_000 },
      { variant: "B", impressions: 0, clicks: 0, conversions: 0, spendKrw: 0 },
    ]);
    expect(a).toMatchObject({ ctr: 0.05, cvr: 0.1, cpaKrw: 2000 });
    expect(b).toMatchObject({ ctr: null, cvr: null, cpaKrw: null });
  });
});

describe("toCampaignRequest", () => {
  it("drops CPA-only fields for CPC and sends ISO dates", () => {
    const req = toCampaignRequest({ ...BASE, partnerId: " " }, "EVEN");
    expect(req).toMatchObject({ bidKrw: 500, pacing: "EVEN", startAt: BASE.startAt, endAt: BASE.endAt });
    expect(req).not.toHaveProperty("partnerId");
    expect(req).not.toHaveProperty("cpaCapKrw");
  });

  it("sends the bid for FIXED, which is the per-impression price", () => {
    const req = toCampaignRequest({ ...BASE, pricingModel: "FIXED" }, "EVEN");
    expect(req).toMatchObject({ bidKrw: 500 });
    expect(req).not.toHaveProperty("cpaCapKrw");
  });

  it("requires a bid for FIXED in the pre-check", () => {
    expect(campaignErrors({ ...BASE, pricingModel: "FIXED", bidKrw: 0 })).toContain("gr.err.bid");
  });

  it("sends partner, CPA cap and null bid for CPA", () => {
    const req = toCampaignRequest({ ...BASE, pricingModel: "CPA", partnerId: "p-9", cpaCapKrw: 3000 }, "ASAP");
    expect(req).toMatchObject({ bidKrw: null, partnerId: "p-9", cpaCapKrw: 3000, pacing: "ASAP" });
  });
});

describe("creativeErrors", () => {
  it("validates BLOCK fields and https urls", () => {
    const ok = { kind: "BLOCK" as const, variant: "A", headline: "Sale", imageUrl: "https://a.kovil.example/x.png", ctaUrl: "https://kovil.example" };
    expect(creativeErrors(ok)).toEqual([]);
    expect(creativeErrors({ ...ok, variant: "bad variant!", headline: "", ctaUrl: "http://x" })).toEqual([
      "gr.err.variant", "gr.err.headline", "gr.err.ctaUrl",
    ]);
  });

  it("delegates HTML creatives to the HTML allowlist", () => {
    expect(creativeErrors({ kind: "HTML", html: "<script>1</script>" })).toEqual(["gr.err.htmlScript"]);
  });
});
