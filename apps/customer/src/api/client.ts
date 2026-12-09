import { API_BASE_URL, DEMO } from "./config";

/** RFC 9457 problem: the UI maps `code` to a localized message, never shows raw internals. */
export class ApiError extends Error {
  constructor(readonly status: number, readonly code: string, readonly detail?: string) {
    super(code);
    this.name = "ApiError";
  }
}

export interface RequestOptions {
  method?: "GET" | "POST" | "PATCH" | "PUT" | "DELETE";
  body?: unknown;
  token?: string | undefined;
  locale?: string | undefined;
  idempotencyKey?: string;
  stepUpToken?: string;
}

export async function apiRequest<T>(path: string, opts: RequestOptions = {}): Promise<T> {
  // Demo fixtures load on demand so the production bundle does not carry them.
  if (DEMO) return (await import("../mock/demo")).demoResponse(path, opts.method ?? "GET") as T;
  if (!API_BASE_URL) throw new Error("EXPO_PUBLIC_API_URL is not set");
  const headers: Record<string, string> = { Accept: "application/json" };
  if (opts.body !== undefined) headers["Content-Type"] = "application/json";
  if (opts.token) headers.Authorization = `Bearer ${opts.token}`;
  if (opts.locale) headers["Accept-Language"] = opts.locale;
  if (opts.idempotencyKey) headers["Idempotency-Key"] = opts.idempotencyKey;
  if (opts.stepUpToken) headers["X-Step-Up-Token"] = opts.stepUpToken;
  const res = await fetch(`${API_BASE_URL}${path}`, {
    method: opts.method ?? "GET",
    headers,
    ...(opts.body === undefined ? {} : { body: JSON.stringify(opts.body) }),
  });
  if (!res.ok) {
    const problem = (await res.json().catch(() => ({}))) as { code?: unknown; detail?: unknown };
    throw new ApiError(
      res.status,
      typeof problem.code === "string" ? problem.code : "UNKNOWN",
      typeof problem.detail === "string" ? problem.detail : undefined,
    );
  }
  // 202 (OTP sent) and 204 (logout) carry no body.
  const text = await res.text();
  return (text ? JSON.parse(text) : undefined) as T;
}
