import type { ApiClient } from "./client";
import type { Page } from "./types";

// Contract: packages/api/openapi.yaml adsAdmin paths, plus docs/openapi-pending/ads-admin.yaml (GET list, PATCH,
// creatives GET, ab-results GET). Until that fragment merges, these routes are not yet in the generated contract.
export type AdPlacement =
  | "HOME_BANNER" | "CATEGORY_BANNER" | "SEARCH_BANNER" | "CAMPAIGN_LANDING" | "SELLER_PROMOTION" | "SPONSORED_PRODUCT" | "SPONSORED_CATEGORY";
export type PricingModel = "CPC" | "FIXED" | "CPA";
export type OwnerType = "STAFF" | "SELLER" | "PARTNER";
export type Pacing = "EVEN" | "ASAP";
export type CampaignStatus = "DRAFT" | "ACTIVE" | "PAUSED" | "ENDED";
export type CreativeKind = "BLOCK" | "HTML";

export interface CampaignRequest {
  name: string;
  ownerType: OwnerType;
  ownerId: string;
  partnerId?: string;
  pricingModel: PricingModel;
  /** CPC max bid per click, FIXED price per impression. null for CPA (payout is the cap). */
  bidKrw: number | null;
  cpaCapKrw?: number;
  budgetKrw: number;
  pacing: Pacing;
  startAt: string;
  endAt: string;
}

export interface CampaignPatch {
  name?: string;
  bidKrw?: number;
  cpaCapKrw?: number;
  budgetKrw?: number;
  pacing?: Pacing;
  startAt?: string;
  endAt?: string;
  status?: Exclude<CampaignStatus, "DRAFT">;
}

export interface CampaignView {
  id: string;
  name: string;
  ownerType: OwnerType;
  ownerId: string;
  partnerId: string | null;
  pricingModel: PricingModel;
  bidKrw: number;
  cpaCapKrw: number | null;
  budgetKrw: number;
  spentKrw: number;
  pacing: Pacing;
  startAt: string;
  endAt: string;
  status: CampaignStatus;
}

export interface CampaignFilter {
  status?: CampaignStatus;
  placement?: AdPlacement;
  partner?: string;
}

export interface FlightRequest {
  placement: AdPlacement;
  locales?: string[];
  weight?: number;
}

export interface CreativeRequest {
  kind: CreativeKind;
  variant?: string;
  locale?: string;
  headline?: string;
  cta?: string;
  imageUrl?: string;
  ctaUrl?: string;
  html?: string;
}

export interface CreativeSummary {
  id: string;
  kind: CreativeKind;
  variant: string;
  locale: string | null;
  review: "REVIEW" | "APPROVED" | "REJECTED";
  impressions: number;
  clicks: number;
  /** BLOCK: headline, cta, imageUrl, ctaUrl. HTML: html. */
  payload: { headline?: string; cta?: string; imageUrl?: string; ctaUrl?: string; html?: string };
}

export interface VariantResult {
  variant: string;
  impressions: number;
  clicks: number;
  conversions: number;
  spendKrw: number;
  ctr: number | null;
  cvr: number | null;
}

export const createAdsAdminApi = (api: ApiClient) => ({
  campaigns: (cursor?: string, filter: CampaignFilter = {}) =>
    api.get<Page<CampaignView>>("/v1/admin/ads/campaigns", { ...filter, cursor }),
  createCampaign: (body: CampaignRequest) => api.send<{ id: string }>("POST", "/v1/admin/ads/campaigns", body),
  updateCampaign: (id: string, patch: CampaignPatch) => api.send<CampaignView>("PATCH", `/v1/admin/ads/campaigns/${id}`, patch),
  addFlight: (campaignId: string, body: FlightRequest) =>
    api.send<{ id: string }>("POST", `/v1/admin/ads/campaigns/${campaignId}/flights`, body),
  creatives: (campaignId: string) => api.get<CreativeSummary[]>(`/v1/admin/ads/campaigns/${campaignId}/creatives`),
  createCreative: (campaignId: string, body: CreativeRequest) =>
    api.send<{ id: string }>("POST", `/v1/admin/ads/campaigns/${campaignId}/creatives`, body),
  reviewCreative: (creativeId: string, approve: boolean) =>
    api.send<void>("POST", `/v1/admin/ads/creatives/${creativeId}/review`, { approve }),
  variantResults: (campaignId: string) => api.get<VariantResult[]>(`/v1/admin/ads/campaigns/${campaignId}/ab-results`),
});

export type AdsAdminApi = ReturnType<typeof createAdsAdminApi>;
