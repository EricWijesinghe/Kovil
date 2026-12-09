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

/** Creates the account unverified and mails a link (C-09). No session until the link is confirmed and the user signs in. */
export async function signUpWithPassword(input: {
  email: string;
  password: string;
  name: string;
  birthDate: string;
  consents: SignUpConsents;
}): Promise<void> {
  if (USE_MOCK) return;
  await apiRequest<void>("/v1/auth/password/sign-up", { method: "POST", body: input });
}

/** Mail link landing (C-09). Single use; throws LINK_INVALID when expired or used. */
export async function verifyEmail(token: string): Promise<void> {
  if (USE_MOCK) return;
  await apiRequest<void>("/v1/auth/email/verify", { method: "POST", body: { token } });
}

/** Re-sends the verification link; the server answers the same for unknown addresses. */
export async function resendVerificationEmail(email: string): Promise<void> {
  if (USE_MOCK) return;
  await apiRequest<void>("/v1/auth/email/resend", { method: "POST", body: { email } });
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

/** Sends a reset link (C-11). The server answers 202 for every address. */
export async function requestPasswordReset(email: string): Promise<void> {
  if (USE_MOCK) return;
  await apiRequest<void>("/v1/auth/password/reset", { method: "POST", body: { email } });
}

/** Sets the new password from the link token (C-11). Throws LINK_INVALID or PASSWORD_BREACHED. */
export async function confirmPasswordReset(token: string, password: string): Promise<void> {
  if (USE_MOCK) return;
  await apiRequest<void>("/v1/auth/password/reset/confirm", { method: "POST", body: { token, password } });
}

/** Null kakaoClientId while the control center has Kakao login dormant. */
export interface SignInOptions {
  kakaoClientId: string | null;
}

export async function getSignInOptions(): Promise<SignInOptions> {
  if (USE_MOCK) return { kakaoClientId: null };
  return apiRequest<SignInOptions>("/v1/auth/sign-in-options");
}

export async function signInWithKakao(code: string, redirectUri: string): Promise<Session> {
  if (USE_MOCK) return mockSession("kakao-user");
  return apiRequest<Session>("/v1/auth/kakao/sign-in", { method: "POST", body: { code, redirectUri } });
}
