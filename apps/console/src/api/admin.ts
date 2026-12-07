import type { ApiClient } from "./client";
import type {
  AdminUser, AuditEntry, CampaignDraft, CampaignItem, KpiSummary, Me, OrderItem, Page, ReviewDetail, ReviewItem,
  LoginChallenge, SellerItem, SettingItem,
} from "./types";

export const createAdminApi = (api: ApiClient) => ({
  me: () => api.get<Me>("/v1/admin/me"),
  challenge: (email: string) => api.send<LoginChallenge>("POST", "/v1/admin/auth/challenge", { email }),
  passkeyVerify: (challengeId: string, credential: unknown) =>
    api.send<void>("POST", "/v1/admin/auth/passkey", { challengeId, credential }),
  totpVerify: (challengeId: string, code: string) => api.send<void>("POST", "/v1/admin/auth/totp", { challengeId, code }),
  logout: () => api.send<void>("POST", "/v1/admin/auth/logout"),
  kpis: () => api.get<KpiSummary>("/v1/admin/kpis"),

  reviewQueue: (cursor?: string) => api.get<Page<ReviewItem>>("/v1/admin/products/review", { cursor }),
  reviewDetail: (id: string) => api.get<ReviewDetail>(`/v1/admin/products/${id}`),
  approve: (id: string, version: string) => api.send<void>("POST", `/v1/admin/products/${id}/approve`, { version }),
  reject: (id: string, reason: string) => api.send<void>("POST", `/v1/admin/products/${id}/reject`, { reason }),

  sellers: (cursor?: string) => api.get<Page<SellerItem>>("/v1/admin/sellers", { cursor }),
  orders: (cursor?: string) => api.get<Page<OrderItem>>("/v1/admin/orders", { cursor }),

  campaign: (id: string) => api.get<CampaignDraft>(`/v1/admin/campaigns/${id}`),
  campaigns: () => api.get<Page<CampaignItem>>("/v1/admin/campaigns"),
  saveCampaign: (id: string | null, draft: CampaignDraft) =>
    id ? api.send<CampaignItem>("PATCH", `/v1/admin/campaigns/${id}`, draft) : api.send<CampaignItem>("POST", "/v1/admin/campaigns", draft),

  users: (q: string, cursor?: string) => api.get<Page<AdminUser>>("/v1/admin/users", { q, cursor }),
  setRole: (id: string, role: string) => api.send<void>("PATCH", `/v1/admin/users/${id}/role`, { role }),
  setStatus: (id: string, status: AdminUser["status"]) => api.send<void>("PATCH", `/v1/admin/users/${id}/status`, { status }),

  audit: (filter: { actor?: string; action?: string; from?: string; to?: string }, cursor?: string) =>
    api.get<Page<AuditEntry>>("/v1/admin/audit", { ...filter, cursor }),

  settings: () => api.get<SettingItem[]>("/v1/admin/settings"),
  saveSetting: (key: string, value: string) => api.send<void>("PUT", `/v1/admin/settings/${key}`, { value }),
});

export type AdminApi = ReturnType<typeof createAdminApi>;
