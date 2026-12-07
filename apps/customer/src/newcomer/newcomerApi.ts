import { apiRequest } from "../api/client";
import { USE_MOCK } from "../api/config";

// Paths follow docs/openapi-pending/newcomer.yaml (merged into packages/api/openapi.yaml by the merge agent).
export interface NeedSummary { slug: string; name: string }
export interface CategoryRef { id: string; slug: string; name: string; icon: string | null; children: CategoryRef[] }
export interface BundleSummary { id: string; title: string; priceKrw: number; units: number }
export interface NeedDetail { slug: string; name: string; categories: CategoryRef[]; bundles: BundleSummary[] }
export interface BundleComponent { skuId: string; productTitle: string; size: string; color: string; qty: number }
export interface BundleDetail {
  id: string; title: string; priceKrw: number; needSlug: string | null; status: string; units: number; components: BundleComponent[];
}

const MOCK_NEEDS: NeedSummary[] = [
  { slug: "first-week", name: "First week" },
  { slug: "kitchen", name: "Kitchen" },
  { slug: "bathroom", name: "Bathroom" },
  { slug: "sim-bank", name: "SIM and bank" },
];

// shortcut: mock data while EXPO_PUBLIC_API_URL is unset (dev only, USE_MOCK). Remove once the API is live.
const MOCK_BUNDLE: BundleDetail = {
  id: "mock-kit-1", title: "Kitchen starter kit", priceKrw: 18900, needSlug: "kitchen", status: "LIVE", units: 3,
  components: [
    { skuId: "mock-sku-1", productTitle: "Rice 5kg", size: "5kg", color: "-", qty: 1 },
    { skuId: "mock-sku-2", productTitle: "Pan 24cm", size: "24cm", color: "black", qty: 1 },
  ],
};

export async function listNeeds(locale?: string): Promise<{ items: NeedSummary[] }> {
  if (USE_MOCK) return { items: MOCK_NEEDS };
  return apiRequest<{ items: NeedSummary[] }>("/v1/newcomer/needs", { locale });
}

export async function getNeed(slug: string, locale?: string): Promise<NeedDetail> {
  if (USE_MOCK) return { slug, name: MOCK_NEEDS.find((n) => n.slug === slug)?.name ?? slug, categories: [], bundles: [{ id: MOCK_BUNDLE.id, title: MOCK_BUNDLE.title, priceKrw: MOCK_BUNDLE.priceKrw, units: MOCK_BUNDLE.units }] };
  return apiRequest<NeedDetail>(`/v1/newcomer/needs/${encodeURIComponent(slug)}`, { locale });
}

export async function getBundle(id: string, locale?: string): Promise<BundleDetail> {
  if (USE_MOCK) return { ...MOCK_BUNDLE, id };
  return apiRequest<BundleDetail>(`/v1/bundles/${encodeURIComponent(id)}`, { locale });
}
