import type { ConsoleEnv } from "../config/env";
import { getAccessToken, renewAccessToken } from "../auth/staffToken";

/** RFC 9457 problem details. `code` is the stable machine identifier. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    readonly detail?: string,
  ) {
    super(code);
    this.name = "ApiError";
  }
}

export async function toApiError(res: Response): Promise<ApiError> {
  const body = (await res.json().catch(() => ({}))) as { code?: unknown; detail?: unknown };
  const code = typeof body.code === "string" ? body.code : `HTTP_${res.status}`;
  const detail = typeof body.detail === "string" ? body.detail : undefined;
  return new ApiError(res.status, code, detail);
}

export interface ApiClient {
  get<T>(path: string, query?: Record<string, string | undefined>, headers?: Record<string, string>): Promise<T>;
  send<T>(method: "POST" | "PATCH" | "PUT" | "DELETE", path: string, body?: unknown, headers?: Record<string, string>): Promise<T>;
}

const withQuery = (path: string, query?: Record<string, string | undefined>): string => {
  const entries = Object.entries(query ?? {}).filter((e): e is [string, string] => e[1] !== undefined && e[1] !== "");
  return entries.length ? `${path}?${new URLSearchParams(entries).toString()}` : path;
};

/** Auth routes answer 401 for bad credentials, so they never trigger a silent renewal. */
const canRenew = (path: string): boolean => !path.startsWith("/v1/admin/auth/");

/**
 * Bearer access token from memory on every call; `credentials: include` carries the HttpOnly refresh
 * cookie for renewal. A 401 on a session route renews once and retries. Idempotency keys are added by the caller for money routes.
 */
export function createApiClient(env: Pick<ConsoleEnv, "apiBase">, lang: string, fetchFn: typeof fetch = fetch): ApiClient {
  const send = (method: string, path: string, body?: unknown, extra?: Record<string, string>) => {
    const token = getAccessToken();
    return fetchFn(`${env.apiBase}${path}`, {
      method,
      credentials: "include",
      headers: {
        Accept: "application/json",
        "Accept-Language": lang,
        ...(body ? { "Content-Type": "application/json" } : {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...extra,
      },
      ...(body === undefined ? {} : { body: JSON.stringify(body) }),
    });
  };
  const call = async <T>(method: string, path: string, body?: unknown, extra?: Record<string, string>): Promise<T> => {
    let res = await send(method, path, body, extra);
    if (res.status === 401 && canRenew(path) && (await renewAccessToken(env.apiBase, fetchFn))) {
      res = await send(method, path, body, extra);
    }
    if (!res.ok) throw await toApiError(res);
    return (res.status === 204 ? undefined : await res.json()) as T;
  };
  return {
    get: <T>(path: string, query?: Record<string, string | undefined>, headers?: Record<string, string>) =>
      call<T>("GET", withQuery(path, query), undefined, headers),
    send: <T>(method: "POST" | "PATCH" | "PUT" | "DELETE", path: string, body?: unknown, headers?: Record<string, string>) =>
      call<T>(method, path, body, headers),
  };
}
