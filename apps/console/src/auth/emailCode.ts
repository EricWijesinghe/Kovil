import { toApiError } from "../api/client";
import type { RecoveryCodes, TotpSetup } from "../api/types";

/** Public setting that carries the Cloudflare Turnstile site key (publishable, never the secret). */
export const TURNSTILE_SITE_KEY_SETTING = "integrations.turnstile.site_key";

const SETUP_HEADER = "X-Developer-Bootstrap-Token";

/**
 * Enrollment-only sessions (ADR-063 first sign-in) carry no refresh token and work only on TOTP setup,
 * TOTP confirm and logout. A full session is a customer session: the console never adopts either.
 */
export type VerifyResult = { kind: "enrollment"; token: string } | { kind: "session"; token: string };

interface PostOptions {
  body?: unknown;
  bearer?: string;
  headers?: Record<string, string>;
}

/**
 * Customer email-code and enrollment calls. Raw fetch, not the console client: no staff bearer, no
 * refresh cookie, no silent renewal. The enrollment token is passed explicitly and kept by the caller in memory.
 */
export function createEmailCodeApi(apiBase: string, fetchFn: typeof fetch = fetch) {
  const post = async <T>(path: string, { body, bearer, headers }: PostOptions = {}): Promise<T> => {
    const res = await fetchFn(`${apiBase}${path}`, {
      method: "POST",
      credentials: "omit",
      headers: {
        Accept: "application/json",
        ...(body === undefined ? {} : { "Content-Type": "application/json" }),
        ...(bearer ? { Authorization: `Bearer ${bearer}` } : {}),
        ...headers,
      },
      ...(body === undefined ? {} : { body: JSON.stringify(body) }),
    });
    if (!res.ok) throw await toApiError(res);
    return (res.status === 200 ? await res.json() : undefined) as T;
  };

  return {
    requestCode: (email: string, turnstileToken: string) => post<void>("/v1/auth/otp/email", { body: { email, turnstileToken } }),
    verifyCode: async (email: string, code: string, setupCode: string): Promise<VerifyResult> => {
      const filled = setupCode.trim() !== "";
      const session = await post<{ accessToken: string; refreshToken?: string | null }>("/v1/auth/otp/verify", {
        body: { email, code },
        headers: filled ? { [SETUP_HEADER]: setupCode.trim() } : {},
      });
      return { kind: session.refreshToken ? "session" : "enrollment", token: session.accessToken };
    },
    totpSetup: (token: string) => post<TotpSetup>("/v1/admin/mfa/totp/setup", { bearer: token }),
    totpConfirm: (token: string, code: string) => post<RecoveryCodes>("/v1/admin/mfa/totp/confirm", { bearer: token, body: { code } }),
    logout: (token: string) => post<void>("/v1/auth/logout", { bearer: token }),
    turnstileSiteKey: async (): Promise<string | null> => {
      const res = await fetchFn(`${apiBase}/v1/config/public?audience=customer`, { credentials: "omit", headers: { Accept: "application/json" } });
      if (!res.ok) throw await toApiError(res);
      const doc = (await res.json()) as { settings?: Record<string, unknown> };
      const key = doc.settings?.[TURNSTILE_SITE_KEY_SETTING];
      return typeof key === "string" && key.trim() !== "" ? key.trim() : null;
    },
  };
}

export type EmailCodeApi = ReturnType<typeof createEmailCodeApi>;
