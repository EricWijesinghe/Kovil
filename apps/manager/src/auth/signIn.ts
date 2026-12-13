import { ApiError } from "../api/errors";
import type { LoginChallenge, Me } from "../api/staff";
import { guarded } from "../turnstile/token";
import { isManagerRole } from "./policy";
import type { Renewal } from "./tokenStore";

/** What the sign-in flow needs; injected so the flow is testable without React Native. */
export interface SignInDeps {
  turnstileSiteKey(): Promise<string | null>;
  turnstileToken(siteKey: string): Promise<string>;
  challenge(email: string, turnstileToken: string): Promise<LoginChallenge>;
  totpVerify(challengeId: string, code: string): Promise<void>;
  renew(): Promise<Renewal>;
  me(): Promise<Me>;
  logout(): Promise<void>;
}

export type ChallengeStep = { kind: "totp"; challengeId: string } | { kind: "passkeyOnly" };

/** Thrown when the account is valid but holds no staff role: its session is ended before throwing. */
export const NOT_STAFF = new ApiError(403, "NOT_STAFF");

/** Email plus a fresh Turnstile token opens a challenge. Passkey-only accounts must use the PC console. */
export async function startSignIn(deps: SignInDeps, email: string): Promise<ChallengeStep> {
  const challenge = await guarded(
    { siteKey: deps.turnstileSiteKey, getToken: deps.turnstileToken },
    (token) => deps.challenge(email.trim(), token),
  );
  return challenge.totpAllowed
    ? { kind: "totp", challengeId: challenge.challengeId }
    : { kind: "passkeyOnly" };
}

async function staffOnly(deps: SignInDeps): Promise<Me> {
  const me = await deps.me();
  if (isManagerRole(me.role)) return me;
  await endSession(deps).catch(() => undefined);
  throw NOT_STAFF;
}

/** TOTP completes sign-in; the server sets the refresh cookie and returns the access token. */
export async function finishSignIn(deps: SignInDeps, challengeId: string, code: string): Promise<Me> {
  await deps.totpVerify(challengeId, code.trim());
  return staffOnly(deps);
}

/** Thrown when the server could not be reached to renew: the app shows a retry screen, not sign-in. */
export const RENEW_UNAVAILABLE = new TypeError("RENEW_UNAVAILABLE");

/** App start: renew from the native refresh cookie. Null means signed out; network errors propagate for a retry screen. */
export async function restoreSession(deps: SignInDeps): Promise<Me | null> {
  const renewal = await deps.renew();
  if (renewal === "denied") return null;
  if (renewal === "error") throw RENEW_UNAVAILABLE;
  try {
    return await staffOnly(deps);
  } catch (e) {
    if (e === NOT_STAFF || (e instanceof ApiError && e.status === 401)) return null;
    throw e;
  }
}

/**
 * Sign-out must end the server session even with an expired access token: renew first when logout answers 401, then
 * log out again. Throws when the server cannot be reached, so the UI never claims a sign-out that did not happen.
 */
export async function endSession(deps: Pick<SignInDeps, "renew" | "logout">): Promise<void> {
  try {
    await deps.logout();
  } catch (e) {
    if (!(e instanceof ApiError && e.status === 401)) throw e;
    const renewal = await deps.renew();
    if (renewal === "denied") return; // the refresh cookie is already dead: nothing left to revoke
    if (renewal === "error") throw RENEW_UNAVAILABLE;
    await deps.logout();
  }
}
