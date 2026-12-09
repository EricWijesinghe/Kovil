import { apiRequest } from "./client";
import { USE_MOCK } from "./config";
import type { Session } from "./types";

// Dev-only mock session (USE_MOCK). Paths and bodies follow openapi.yaml v0.2.0 (auth tag).
const mockSession = (email: string): Session => ({
  accessToken: "mock-token",
  refreshToken: "mock-refresh",
  me: { id: "u-mock", name: email.split("@")[0] ?? "guest", locale: "ko", roles: email.includes("seller") ? ["CUSTOMER", "SELLER"] : ["CUSTOMER"] },
});

export async function signInWithPassword(email: string, password: string): Promise<Session> {
  if (USE_MOCK) return mockSession(email);
  return apiRequest<Session>("/v1/auth/password/sign-in", { method: "POST", body: { email, password } });
}

/** Consents: terms and privacy are required; marketing is optional. termsVersion must match the server. */
export interface SignUpConsents {
  terms: boolean;
  privacy: boolean;
  marketing: boolean;
  termsVersion: string;
}

export async function signUpWithPassword(input: {
  email: string;
  password: string;
  name: string;
  birthDate: string;
  consents: SignUpConsents;
}): Promise<Session> {
  if (USE_MOCK) return mockSession(input.email);
  return apiRequest<Session>("/v1/auth/password/sign-up", { method: "POST", body: input });
}

/** Foreigners without a KR number (FR-CUS-003, ADR-011). */
export async function requestEmailOtp(email: string): Promise<void> {
  if (USE_MOCK) return;
  await apiRequest<void>("/v1/auth/otp/email", { method: "POST", body: { email } });
}

/** KR phone OTP: 6 digits, 5 min, 5 attempts (FR-CUS-002). */
export async function requestPhoneOtp(phone: string): Promise<void> {
  if (USE_MOCK) return;
  await apiRequest<void>("/v1/auth/otp/phone", { method: "POST", body: { phone } });
}

/** Rotates the refresh token. Mobile passes the stored token; web omits it and sends the cookie. */
export async function refreshSession(refreshToken?: string): Promise<Session> {
  if (USE_MOCK) return mockSession("refreshed");
  return apiRequest<Session>("/v1/auth/refresh", { method: "POST", body: refreshToken ? { refreshToken } : undefined });
}

export async function logout(token: string | undefined): Promise<void> {
  if (USE_MOCK) return;
  await apiRequest<void>("/v1/auth/logout", { method: "POST", token });
}

export async function verifyOtp(target: { email: string } | { phone: string }, code: string): Promise<Session> {
  if (USE_MOCK) return mockSession("email" in target ? target.email : target.phone);
  return apiRequest<Session>("/v1/auth/otp/verify", { method: "POST", body: { ...target, code } });
}

/** Emails a reset link. Always resolves (202) so the screen cannot reveal which emails exist. */
export async function requestPasswordReset(email: string): Promise<void> {
  if (USE_MOCK) return;
  await apiRequest<void>("/v1/auth/password/reset", { method: "POST", body: { email } });
}

/** Sets the new password from a reset link. Rejects with EMAIL_LINK_INVALID once used or expired. */
export async function confirmPasswordReset(token: string, password: string): Promise<void> {
  if (USE_MOCK) return;
  await apiRequest<void>("/v1/auth/password/reset/confirm", { method: "POST", body: { token, password } });
}

/** Marks the address verified from the link in the sign-up email. */
export async function confirmEmailVerification(token: string): Promise<void> {
  if (USE_MOCK) return;
  await apiRequest<void>("/v1/auth/password/verify-email/confirm", { method: "POST", body: { token } });
}

/** Sends a fresh verification link to the signed-in user's address (202). */
export async function resendVerificationEmail(token: string | undefined): Promise<void> {
  if (USE_MOCK) return;
  await apiRequest<void>("/v1/auth/password/verify-email/resend", { method: "POST", token });
}

/** Null kakaoClientId while the control center has Kakao login dormant. */
/**
 * Null means that provider (or that platform's Google client) is dormant; its button stays hidden.
 * Google has one OAuth client per platform: iOS, Android and web (Google does not allow a custom scheme).
 */
export interface SignInOptions {
  kakaoClientId: string | null;
  googleIosClientId: string | null;
  googleAndroidClientId: string | null;
  googleWebClientId: string | null;
  appleClientId: string | null;
}

export const NO_PROVIDERS: SignInOptions = {
  kakaoClientId: null,
  googleIosClientId: null,
  googleAndroidClientId: null,
  googleWebClientId: null,
  appleClientId: null,
};

export async function getSignInOptions(): Promise<SignInOptions> {
  if (USE_MOCK) return NO_PROVIDERS;
  return apiRequest<SignInOptions>("/v1/auth/sign-in-options");
}

/** Google and Apple: the provider's ID token is verified server-side (#686). */
export async function signInWithIdToken(provider: "google" | "apple", idToken: string): Promise<Session> {
  if (USE_MOCK) return mockSession(`${provider}-user`);
  return apiRequest<Session>(`/v1/auth/${provider}/sign-in`, { method: "POST", body: { idToken } });
}

export async function signInWithKakao(code: string, redirectUri: string): Promise<Session> {
  if (USE_MOCK) return mockSession("kakao-user");
  return apiRequest<Session>("/v1/auth/kakao/sign-in", { method: "POST", body: { code, redirectUri } });
}
