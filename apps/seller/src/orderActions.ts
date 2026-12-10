import { SellerApiError } from "./apiError";

/** Code shown when a request never reached the server (network failure, aborted fetch). */
export const CLIENT_ERROR_CODE = "NETWORK_ERROR";

export interface RowResult {
  readonly id: string;
  readonly ok: boolean;
  readonly code?: string;
}

/** Server problem code when present; anything else is reported, never swallowed. */
export function errorCode(error: unknown): string {
  return error instanceof SellerApiError ? error.code : CLIENT_ERROR_CODE;
}

async function runOne(id: string, action: (id: string) => Promise<unknown>): Promise<RowResult> {
  try {
    await action(id);
    return { id, ok: true };
  } catch (error) {
    return { id, ok: false, code: errorCode(error) };
  }
}

/** Runs one request per order and reports each outcome; one failing order does not stop the others. */
export function runPerOrder(ids: readonly string[], action: (id: string) => Promise<unknown>): Promise<readonly RowResult[]> {
  return Promise.all(ids.map((id) => runOne(id, action)));
}

export const failedIds = (results: readonly RowResult[]): readonly string[] => results.filter((r) => !r.ok).map((r) => r.id);
