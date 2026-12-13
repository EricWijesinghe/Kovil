import { safeReturnTo } from "./validate";

const PROFILE = "/(shop)/(tabs)/profile";
const VISIBLE_LOCAL = 6;
const MIN_HIDDEN = 2;
const MASK = "••";

export type GateTarget = { kind: "proceed" } | { kind: "prompt"; returnTo: string | undefined };

/** A signed-in user proceeds; a guest gets the login sheet with a same-app returnTo only (C-04). */
export function gateTarget(token: string | undefined, returnTo: string | undefined): GateTarget {
  if (token) return { kind: "proceed" };
  const safe = safeReturnTo(returnTo, "");
  return { kind: "prompt", returnTo: safe === "" ? undefined : safe };
}

/** Kakao authorize URL; `state` carries returnTo back to the callback route. */
export function kakaoAuthorizeUrl(clientId: string, redirectUri: string, returnTo?: string): string {
  const q = new URLSearchParams({ client_id: clientId, redirect_uri: redirectUri, response_type: "code" });
  if (returnTo) q.set("state", returnTo);
  return `https://kauth.kakao.com/oauth/authorize?${q.toString()}`;
}

/** Where the Kakao callback goes after sign-in. */
export const kakaoReturnTo = (state: string | undefined): string => safeReturnTo(state, PROFILE);

/** Masked email for the "already signed up" card (prototype c-email-exists: mia.tr••@gmail.com). */
export function maskEmail(raw: string): string {
  const email = raw.trim();
  const at = email.lastIndexOf("@");
  if (at <= 0) return email;
  const local = email.slice(0, at);
  const keep = Math.max(0, Math.min(VISIBLE_LOCAL, local.length - MIN_HIDDEN));
  return `${local.slice(0, keep)}${MASK}${email.slice(at)}`;
}
