import { apiRequest } from "../api/client";

// Paths follow docs/openapi-pending/newcomer.yaml (merged into packages/api/openapi.yaml by the merge agent).
export interface NeedSummary { slug: string; name: string }
export interface CategoryRef { id: string; slug: string; name: string; icon: string | null; children: CategoryRef[] }
export interface BundleSummary { id: string; title: string; priceKrw: number; units: number }
export interface NeedDetail { slug: string; name: string; categories: CategoryRef[]; bundles: BundleSummary[] }
export interface BundleComponent { skuId: string; productTitle: string; size: string; color: string; qty: number }
export interface BundleDetail {
  id: string; title: string; priceKrw: number; needSlug: string | null; status: string; units: number; components: BundleComponent[];
}

export async function listNeeds(locale?: string): Promise<{ items: NeedSummary[] }> {
  return apiRequest<{ items: NeedSummary[] }>("/v1/newcomer/needs", { locale });
}

export async function getNeed(slug: string, locale?: string): Promise<NeedDetail> {
  return apiRequest<NeedDetail>(`/v1/newcomer/needs/${encodeURIComponent(slug)}`, { locale });
}

export async function getBundle(id: string, locale?: string): Promise<BundleDetail> {
  return apiRequest<BundleDetail>(`/v1/bundles/${encodeURIComponent(id)}`, { locale });
}
