/** RFC 9457 problem details. `code` is the stable machine identifier; `detail` is never shown to staff. */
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

export const hasCode = (e: unknown, code: string): boolean => e instanceof ApiError && e.code === code;

/** Message keys for stable problem codes; anything else is the generic error. */
export type ErrorKey =
  "err.stepUp" | "err.forbidden" | "err.conflict" | "err.notFound" | "err.network" | "err.generic";

export function errorKey(e: unknown): ErrorKey {
  if (e instanceof TypeError) return "err.network";
  if (!(e instanceof ApiError)) return "err.generic";
  if (e.code === "STEP_UP_REQUIRED") return "err.stepUp";
  if (e.status === 403) return "err.forbidden";
  if (e.status === 404) return "err.notFound";
  if (e.status === 409) return "err.conflict";
  return "err.generic";
}
