import { apiRequest } from "./client";
import { USE_MOCK } from "./config";
import type { Session } from "./types";

// Auth contract is not in packages/api yet; paths follow ADR-009/011 and FR-CUS-001..004.
const mockSession = (email: string): Session => ({
  accessToken: "mock-token",
  me: { id: "u-mock", name: email.split("@")[0] ?? "guest", roles: email.includes("seller") ? ["CUSTOMER", "SELLER"] : ["CUSTOMER"] },
});

export async function signInWithPassword(email: string, password: string): Promise<Session> {
  if (USE_MOCK) return mockSession(email);
  return apiRequest<Session>("/v1/auth/password/sign-in", { method: "POST", body: { email, password } });
}

export async function signUpWithPassword(input: { email: string; password: string; name: string }): Promise<Session> {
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

export async function verifyOtp(target: { email: string } | { phone: string }, code: string): Promise<Session> {
  if (USE_MOCK) return mockSession("email" in target ? target.email : target.phone);
  return apiRequest<Session>("/v1/auth/otp/verify", { method: "POST", body: { ...target, code } });
}
