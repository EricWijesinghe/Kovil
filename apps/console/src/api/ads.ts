import type { ApiClient } from "./client";
import type { Page } from "./types";

// Contract: openapi.yaml adsAdmin paths (POST/PUT only). GET list/detail paths below are NOT in the contract yet
// (see docs/wiring/console-growth.md); they follow the cursor Page shape and must be confirmed before release.
export type AdPlacement =
  | "HOME_BANNER" | "CATEGORY_BANNER" | "SEARCH_BANNER" | "CAMPAIGN_LANDING" | "SELLER_PROMOTION" | "SPONSORED_PRODUCT" | "SPONSORED_CATEGORY";
export type PricingModel = "CPC" | "FIXED" | "CPA";
export type OwnerType = "STAFF" | "SELLER" | "PARTNER";
export type Pacing = "EVEN" | "ASAP";
export type CampaignStatus = "ACTIVE" | "PAUSED" | "ENDED";
export type CreativeKind = "BLOCK" | "HTML";

export interface CampaignRequest {
  name: string;
  ownerType: OwnerType;
  ownerId: string;
  partnerId?: string;
  pricingModel: PricingModel;
  bidKrw: number | null;
  cpaCapKrw?: number;
  budgetKrw: number;
  pacing: Pacing;
  startAt: string;
  endAt: string;
}

export interface CampaignSummary extends CampaignRequest {
  id: string;
  status: CampaignStatus;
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

export interface CreativeSummary extends CreativeRequest {
  id: string;
  review: "REVIEW" | "APPROVED" | "REJECTED";
}

export interface VariantResult {
  variant: string;
  impressions: number;
  clicks: number;
  conversions: number;
  spendKrw: number;
}

export const createAdsAdminApi = (api: ApiClient) => ({
  campaigns: (cursor?: string) => api.get<Page<CampaignSummary>>("/v1/admin/ads/campaigns", { cursor }),
  createCampaign: (body: CampaignRequest) => api.send<{ id: string }>("POST", "/v1/admin/ads/campaigns", body),
  setCampaignStatus: (id: string, status: CampaignStatus) =>
    api.send<void>("PUT", `/v1/admin/ads/campaigns/${id}/status`, { status }),
  addFlight: (campaignId: string, body: FlightRequest) =>
    api.send<{ id: string }>("POST", `/v1/admin/ads/campaigns/${campaignId}/flights`, body),
  creatives: (campaignId: string) => api.get<CreativeSummary[]>(`/v1/admin/ads/campaigns/${campaignId}/creatives`),
  createCreative: (campaignId: string, body: CreativeRequest) =>
    api.send<{ id: string }>("POST", `/v1/admin/ads/campaigns/${campaignId}/creatives`, body),
  reviewCreative: (creativeId: string, approve: boolean) =>
    api.send<void>("POST", `/v1/admin/ads/creatives/${creativeId}/review`, { approve }),
  variantResults: (campaignId: string) => api.get<VariantResult[]>(`/v1/admin/ads/campaigns/${campaignId}/variants`),
});

export type AdsAdminApi = ReturnType<typeof createAdsAdminApi>;
