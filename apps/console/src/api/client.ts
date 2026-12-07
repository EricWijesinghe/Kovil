import type { ConsoleEnv } from "../config/env";
import { transport } from "./transport";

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
  get<T>(path: string, query?: Record<string, string | undefined>): Promise<T>;
  send<T>(method: "POST" | "PATCH" | "PUT" | "DELETE", path: string, body?: unknown, headers?: Record<string, string>): Promise<T>;
}

const withQuery = (path: string, query?: Record<string, string | undefined>): string => {
  const entries = Object.entries(query ?? {}).filter((e): e is [string, string] => e[1] !== undefined && e[1] !== "");
  return entries.length ? `${path}?${new URLSearchParams(entries).toString()}` : path;
};

/** Cookie session (credentials: include); idempotency keys are added by the caller for money routes. */
export function createApiClient(env: Pick<ConsoleEnv, "apiBase">, lang: string, fetchFn: typeof fetch = transport): ApiClient {
  const call = async <T>(method: string, path: string, body?: unknown, extra?: Record<string, string>): Promise<T> => {
    const res = await fetchFn(`${env.apiBase}${path}`, {
      method,
      credentials: "include",
      headers: {
        Accept: "application/json",
        "Accept-Language": lang,
        ...(body ? { "Content-Type": "application/json" } : {}),
        ...extra,
      },
      ...(body === undefined ? {} : { body: JSON.stringify(body) }),
    });
    if (!res.ok) throw await toApiError(res);
    return (res.status === 204 ? undefined : await res.json()) as T;
  };
  return {
    get: <T>(path: string, query?: Record<string, string | undefined>) => call<T>("GET", withQuery(path, query)),
    send: <T>(method: "POST" | "PATCH" | "PUT" | "DELETE", path: string, body?: unknown, headers?: Record<string, string>) =>
      call<T>(method, path, body, headers),
  };
}
