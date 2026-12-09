// Staff access token lives only in memory (ADR-010). The refresh token is an HttpOnly cookie that
// page scripts cannot read, so a reload renews the token through POST /v1/admin/auth/refresh.

let accessToken: string | null = null;
let pendingRenewal: Promise<boolean> | null = null;

export const getAccessToken = (): string | null => accessToken;

export const setAccessToken = (token: string | null): void => {
  accessToken = token;
};

const requestRenewal = async (apiBase: string, fetchFn: typeof fetch): Promise<boolean> => {
  try {
    const res = await fetchFn(`${apiBase}/v1/admin/auth/refresh`, {
      method: "POST",
      credentials: "include",
      headers: { Accept: "application/json" },
    });
    const body = res.ok ? ((await res.json()) as { accessToken?: unknown }) : null;
    accessToken = typeof body?.accessToken === "string" ? body.accessToken : null;
  } catch {
    accessToken = null;
  }
  return accessToken !== null;
};

/** Renews the access token from the refresh cookie. Concurrent callers share one request. */
export const renewAccessToken = (apiBase: string, fetchFn: typeof fetch): Promise<boolean> => {
  pendingRenewal ??= requestRenewal(apiBase, fetchFn).finally(() => {
    pendingRenewal = null;
  });
  return pendingRenewal;
};
