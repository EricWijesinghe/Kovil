import { afterEach } from "vitest";
import { ApiError, createApiClient, toApiError } from "./client";
import { setAccessToken } from "../auth/staffToken";

const env = { apiBase: "https://api.example.test" };

describe("toApiError", () => {
  it("reads the stable problem code", async () => {
    const res = new Response(JSON.stringify({ code: "STEP_UP_REQUIRED", detail: "Passkey needed" }), { status: 403 });
    await expect(toApiError(res)).resolves.toEqual(new ApiError(403, "STEP_UP_REQUIRED", "Passkey needed"));
  });

  it("falls back to HTTP status when the body is not problem JSON", async () => {
    const res = new Response("<html>", { status: 502 });
    await expect(toApiError(res)).resolves.toMatchObject({ status: 502, code: "HTTP_502" });
  });
});

describe("createApiClient", () => {
  it("sends cookies, language, and encodes non-empty query params only", async () => {
    const fetchFn = vi.fn(async () => new Response("[]", { status: 200 }));
    const api = createApiClient(env, "ko", fetchFn as unknown as typeof fetch);
    await api.get("/v1/admin/audit", { actor: "7", action: undefined, cursor: "" });
    const [url, init] = fetchFn.mock.calls[0] as unknown as [string, RequestInit];
    expect(url).toBe("https://api.example.test/v1/admin/audit?actor=7");
    expect(init.credentials).toBe("include");
    expect((init.headers as Record<string, string>)["Accept-Language"]).toBe("ko");
  });

  it("throws ApiError on non-2xx", async () => {
    const fetchFn = vi.fn(async () => new Response(JSON.stringify({ code: "FORBIDDEN" }), { status: 403 }));
    const api = createApiClient(env, "en", fetchFn as unknown as typeof fetch);
    await expect(api.send("POST", "/v1/admin/x", {})).rejects.toMatchObject({ code: "FORBIDDEN", status: 403 });
  });
});

describe("bearer token and renewal", () => {
  afterEach(() => setAccessToken(null));

  it("sends the in-memory access token as a bearer", async () => {
    setAccessToken("access-1");
    const fetchFn = vi.fn(async () => new Response("[]", { status: 200 }));
    const api = createApiClient(env, "en", fetchFn as unknown as typeof fetch);
    await api.get("/v1/admin/me");
    const [, init] = fetchFn.mock.calls[0] as unknown as [string, RequestInit];
    expect((init.headers as Record<string, string>).Authorization).toBe("Bearer access-1");
  });

  it("renews once on 401 and retries the original call", async () => {
    setAccessToken("old");
    const fetchFn = vi
      .fn()
      .mockResolvedValueOnce(new Response("{}", { status: 401 }))
      .mockResolvedValueOnce(new Response(JSON.stringify({ accessToken: "new" }), { status: 200 }))
      .mockResolvedValueOnce(new Response(JSON.stringify({ ok: true }), { status: 200 }));
    const api = createApiClient(env, "en", fetchFn as unknown as typeof fetch);

    await expect(api.get("/v1/admin/me")).resolves.toEqual({ ok: true });

    expect(fetchFn).toHaveBeenCalledTimes(3);
    const [, retry] = fetchFn.mock.calls[2] as unknown as [string, RequestInit];
    expect((retry.headers as Record<string, string>).Authorization).toBe("Bearer new");
  });

  it("never renews on auth routes, so a wrong code is just a 401", async () => {
    const fetchFn = vi.fn(async () => new Response(JSON.stringify({ code: "INVALID_CREDENTIALS" }), { status: 401 }));
    const api = createApiClient(env, "en", fetchFn as unknown as typeof fetch);

    await expect(api.send("POST", "/v1/admin/auth/totp", { challengeId: "c", code: "000000" })).rejects.toMatchObject({ status: 401 });
    expect(fetchFn).toHaveBeenCalledTimes(1);
  });
});
