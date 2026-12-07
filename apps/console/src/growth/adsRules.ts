import type { CampaignRequest, CreativeRequest } from "../api/ads";

/** Pure ads rules. UX pre-checks only: the server re-validates every field (contract is the authority). */

export interface CampaignInput {
  name: string;
  ownerType: "STAFF" | "SELLER" | "PARTNER";
  ownerId: string;
  partnerId: string;
  pricingModel: "CPC" | "FIXED" | "CPA";
  bidKrw: number;
  cpaCapKrw: number;
  budgetKrw: number;
  startAt: string;
  endAt: string;
}

const MAX_NAME = 120;
const MAX_HTML_BYTES = 204_800;
const SCRIPT_TAG = /<\s*script\b/i;
const FRAME_TAG = /<\s*(iframe|object|embed|frame)\b/i;
const EVENT_ATTR = /\son[a-z]+\s*=/i;
const JS_URL = /javascript\s*:/i;

/** Returns i18n error keys (gr.err.*); empty array means the draft passes the pre-check. */
export function campaignErrors(input: CampaignInput): string[] {
  const errors: string[] = [];
  if (input.name.trim().length === 0 || input.name.length > MAX_NAME) errors.push("gr.err.name");
  if (input.ownerId.trim().length === 0) errors.push("gr.err.owner");
  if (!Number.isInteger(input.budgetKrw) || input.budgetKrw < 1) errors.push("gr.err.budget");
  if (input.pricingModel !== "CPA" && (!Number.isInteger(input.bidKrw) || input.bidKrw < 1)) errors.push("gr.err.bid");
  if (input.pricingModel === "CPA") {
    if (input.partnerId.trim().length === 0) errors.push("gr.err.partner");
    if (!Number.isInteger(input.cpaCapKrw) || input.cpaCapKrw < 1) errors.push("gr.err.cpaCap");
  }
  if (input.ownerType === "PARTNER" && input.partnerId.trim().length === 0) errors.push("gr.err.partner");
  const start = Date.parse(input.startAt);
  const end = Date.parse(input.endAt);
  if (Number.isNaN(start) || Number.isNaN(end) || end <= start) errors.push("gr.err.schedule");
  return errors;
}

/** Client-side creative HTML pre-check mirroring the contract allowlist (no script, no on* handlers, 200 KB cap). */
export function creativeHtmlErrors(html: string): string[] {
  const errors: string[] = [];
  if (SCRIPT_TAG.test(html) || JS_URL.test(html)) errors.push("gr.err.htmlScript");
  if (FRAME_TAG.test(html)) errors.push("gr.err.htmlFrame");
  if (EVENT_ATTR.test(html)) errors.push("gr.err.htmlHandler");
  if (new TextEncoder().encode(html).byteLength > MAX_HTML_BYTES) errors.push("gr.err.htmlSize");
  return errors;
}

const VARIANT = /^[A-Za-z0-9_-]{1,16}$/;
const HTTPS = /^https:\/\//i;

/** Creative draft pre-check: BLOCK fields or HTML allowlist, plus variant id and https asset/CTA urls. */
export function creativeErrors(c: CreativeRequest): string[] {
  const errors: string[] = [];
  if (c.variant !== undefined && !VARIANT.test(c.variant)) errors.push("gr.err.variant");
  if (c.kind === "HTML") return [...errors, ...creativeHtmlErrors(c.html ?? "")];
  if (!c.headline?.trim() || c.headline.length > 60) errors.push("gr.err.headline");
  if (c.cta !== undefined && c.cta.length > 20) errors.push("gr.err.cta");
  if (!HTTPS.test(c.imageUrl ?? "")) errors.push("gr.err.imageUrl");
  if (!HTTPS.test(c.ctaUrl ?? "")) errors.push("gr.err.ctaUrl");
  return errors;
}

export interface VariantRow {
  variant: string;
  impressions: number;
  clicks: number;
  conversions: number;
  spendKrw: number;
}

export interface VariantMetrics extends VariantRow {
  ctr: number | null;
  cvr: number | null;
  cpaKrw: number | null;
}

/** Form draft to contract body. bidKrw is required for CPC (max per click) and FIXED (per impression); CPA sends null. */
export function toCampaignRequest(input: CampaignInput, pacing: "EVEN" | "ASAP"): CampaignRequest {
  const partnerId = input.partnerId.trim() || undefined;
  return {
    name: input.name.trim(),
    ownerType: input.ownerType,
    ownerId: input.ownerId.trim(),
    ...(partnerId ? { partnerId } : {}),
    pricingModel: input.pricingModel,
    bidKrw: input.pricingModel === "CPA" ? null : input.bidKrw,
    ...(input.pricingModel === "CPA" ? { cpaCapKrw: input.cpaCapKrw } : {}),
    budgetKrw: input.budgetKrw,
    pacing,
    startAt: new Date(input.startAt).toISOString(),
    endAt: new Date(input.endAt).toISOString(),
  };
}

const ratio = (num: number, den: number): number | null => (den > 0 ? num / den : null);

/** Derived A/B metrics; a null metric means the denominator is zero (render as a dash, never 0). */
export function variantMetrics(rows: VariantRow[]): VariantMetrics[] {
  return rows.map((r) => ({
    ...r,
    ctr: ratio(r.clicks, r.impressions),
    cvr: ratio(r.conversions, r.clicks),
    cpaKrw: ratio(r.spendKrw, r.conversions),
  }));
}
