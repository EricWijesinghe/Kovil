import { NATIVE_CLIENT_HEADERS, type TokenStore } from "../auth/tokenStore";
import { toApiError } from "./errors";

export type Query = Record<string, string | undefined>;

export interface ApiClient {
  get<T>(path: string, query?: Query): Promise<T>;
  send<T>(
    method: "POST" | "PATCH" | "PUT" | "DELETE",
    path: string,
    body?: unknown,
    headers?: Record<string, string>,
  ): Promise<T>;
}

export const withQuery = (path: string, query?: Query): string => {
  const entries = Object.entries(query ?? {}).filter(
    (e): e is [string, string] => e[1] !== undefined && e[1] !== "",
  );
  return entries.length ? `${path}?${new URLSearchParams(entries).toString()}` : path;
};

/** Auth routes answer 401 for bad credentials, so they never trigger a silent renewal. */
const canRenew = (path: string): boolean => !path.startsWith("/v1/admin/auth/");

export interface ClientOptions {
  apiBase: string;
  tokens: TokenStore;
  lang: () => string;
  fetchFn?: typeof fetch;
  /** Called when the server refuses the refresh cookie: the session is over. */
  onSignedOut?: () => void;
}

/**
 * Bearer access token from memory on every call, no cookies; the native-client header makes auth routes use the body.
 * A 401 on a session route renews once and retries; a refused renewal ends the session, a network failure does not.
 */
export function createApiClient({
  apiBase,
  tokens,
  lang,
  fetchFn = fetch,
  onSignedOut,
}: ClientOptions): ApiClient {
  const send = (method: string, path: string, body?: unknown, extra?: Record<string, string>) => {
    const token = tokens.get();
    return fetchFn(`${apiBase}${path}`, {
      method,
      credentials: "omit",
      headers: {
        Accept: "application/json",
        ...NATIVE_CLIENT_HEADERS,
        "Accept-Language": lang(),
        ...(body === undefined ? {} : { "Content-Type": "application/json" }),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...extra,
      },
      ...(body === undefined ? {} : { body: JSON.stringify(body) }),
    });
  };
  /** On 401: reuse a token another call renewed meanwhile; otherwise renew once. Only a refused refresh ends the session. */
  const recover = async (used: string | null): Promise<boolean> => {
    const current = tokens.get();
    if (current !== null && current !== used) return true;
    const result = await tokens.renew();
    if (result === "denied") onSignedOut?.();
    return result === "ok";
  };
  const call = async <T>(
    method: string,
    path: string,
    body?: unknown,
    extra?: Record<string, string>,
  ): Promise<T> => {
    if (!apiBase) throw new Error("EXPO_PUBLIC_API_URL is not set");
    const used = tokens.get();
    let res = await send(method, path, body, extra);
    if (res.status === 401 && canRenew(path) && (await recover(used)))
      res = await send(method, path, body, extra);
    if (!res.ok) throw await toApiError(res);
    const text = res.status === 204 ? "" : await res.text();
    return (text ? JSON.parse(text) : undefined) as T;
  };
  return {
    get: <T>(path: string, query?: Query) => call<T>("GET", withQuery(path, query)),
    send: <T>(
      method: "POST" | "PATCH" | "PUT" | "DELETE",
      path: string,
      body?: unknown,
      headers?: Record<string, string>,
    ) => call<T>(method, path, body, headers),
  };
}
