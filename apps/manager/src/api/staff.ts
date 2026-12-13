import { primaryRole, type Role } from "../auth/policy";
import type { StepUpIssued } from "../auth/stepUp";
import type { TokenStore } from "../auth/tokenStore";
import type { ApiClient } from "./client";

// Shapes follow packages/api/openapi.yaml (AdminMe, LoginChallenge, AdminDashboard) as the console uses them.
export interface Me {
  id: string;
  displayName: string;
  role: Role;
  mfaEnrolled: boolean;
}

export interface LoginChallenge {
  challengeId: string;
  /** Null when the account has no passkey; the Manager signs in with TOTP only. */
  passkey: unknown;
  totpAllowed: boolean;
}

export interface DashboardKpis {
  delayedReplyChats: number;
  helpRequests: number;
  trackingAnomalies: number;
  reportedPosts: number;
  sellerApplications: number;
  productsToday: number;
  productsTouchedToday: number;
  productsReviewedPct: number;
  autoHiddenPosts: number;
  trackingMissingEntry: number;
  trackingNotCollected: number;
  trackingOther: number;
}

export interface AdminDashboard {
  kpis: DashboardKpis;
  commerce?: {
    sales: { date: string; totalKrw: number }[];
    domesticCardPct: number;
    overseasCardPct: number;
    transferPct: number;
    signups: { date: string; newCustomers: number }[];
    surveyCompletePct: number;
    firstPurchasePct: number;
  };
}

interface AdminMeDto {
  id: string;
  displayName: string;
  roles?: unknown[];
  mfaEnrolled: boolean;
}

export const toMe = (m: AdminMeDto): Me => ({
  id: m.id,
  displayName: m.displayName,
  role: primaryRole(m.roles ?? []),
  mfaEnrolled: m.mfaEnrolled,
});

/** Staff sign-in, session and step-up. Access token in memory; refresh token in the device keystore (TokenStore). */
export const createStaffApi = (api: ApiClient, tokens: TokenStore) => ({
  me: () => api.get<AdminMeDto>("/v1/admin/me").then(toMe),
  challenge: (email: string, turnstileToken: string) =>
    api.send<LoginChallenge>("POST", "/v1/admin/auth/challenge", { email, turnstileToken }),
  totpVerify: async (challengeId: string, code: string): Promise<void> => {
    const session = await api.send<{ accessToken?: unknown; refreshToken?: unknown }>(
      "POST",
      "/v1/admin/auth/totp",
      { challengeId, code },
    );
    if (typeof session.accessToken !== "string" || typeof session.refreshToken !== "string") {
      throw new Error("sign-in reply has no native session");
    }
    await tokens.begin({ accessToken: session.accessToken, refreshToken: session.refreshToken });
  },
  logout: () => api.send<void>("POST", "/v1/admin/auth/logout").finally(() => tokens.end()),
  /** Exchanges a TOTP code for a 5 min step-up token (POST /v1/auth/step-up). */
  stepUp: (code: string) => api.send<StepUpIssued>("POST", "/v1/auth/step-up", { code }),
  /** Publishable Turnstile site key from the public runtime config (never the secret); null when unset. */
  turnstileSiteKey: async (): Promise<string | null> => {
    const cfg = await api.get<{ turnstileSiteKey?: unknown }>("/v1/config/public", { audience: "customer" });
    const key = cfg.turnstileSiteKey;
    return typeof key === "string" && key.trim() !== "" ? key.trim() : null;
  },
  dashboard: () => api.get<AdminDashboard>("/v1/admin/dashboard"),
  registerPushToken: (token: string, platform: "IOS" | "ANDROID", locale: string) =>
    api.send<{ id: number }>("POST", "/v1/me/push-tokens", { token, platform, locale }),
  revokePushToken: (id: number) => api.send<void>("DELETE", `/v1/me/push-tokens/${id}`),
});

export type StaffApi = ReturnType<typeof createStaffApi>;
