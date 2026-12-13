import { describe, expect, it, vi } from "vitest";
import { memoryVault } from "../auth/refreshVault";
import { createTokenStore } from "../auth/tokenStore";
import { createApiClient, withQuery } from "./client";
import { ApiError, errorKey } from "./errors";

const json = (status: number, body?: unknown) =>
  new Response(body === undefined ? null : JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });

type Call = [string, RequestInit];

describe("withQuery", () => {
  it("drops empty values", () => {
    expect(withQuery("/x", { a: "1", b: undefined, c: "" })).toBe("/x?a=1");
    expect(withQuery("/x")).toBe("/x");
  });
});

describe("createApiClient", () => {
  it("sends the bearer token, language and native-client header, never cookies", async () => {
    const fetchFn = vi.fn(async () => json(200, { ok: true }));
    const tokens = createTokenStore("https://api", fetchFn as unknown as typeof fetch, memoryVault("r1"));
    tokens.set("t1");
    const api = createApiClient({
      apiBase: "https://api",
      tokens,
      lang: () => "ko",
      fetchFn: fetchFn as unknown as typeof fetch,
    });
    await expect(api.get("/v1/admin/me")).resolves.toEqual({ ok: true });
    const [url, init] = fetchFn.mock.calls[0] as unknown as Call;
    expect(url).toBe("https://api/v1/admin/me");
    expect(init.credentials).toBe("omit");
    expect(init.headers).toMatchObject({
      Authorization: "Bearer t1",
      "Accept-Language": "ko",
      "X-Kovil-Client": "native",
    });
  });

  it("renews once on 401 and retries with the new token", async () => {
    const fetchFn = vi
      .fn<(url: string, init: RequestInit) => Promise<Response>>()
      .mockResolvedValueOnce(json(401, { code: "AUTH_REQUIRED" }))
      .mockResolvedValueOnce(json(200, { accessToken: "t2", refreshToken: "r2" }))
      .mockResolvedValueOnce(json(200, { id: "1" }));
    const tokens = createTokenStore("https://api", fetchFn as unknown as typeof fetch, memoryVault("r1"));
    const api = createApiClient({
      apiBase: "https://api",
      tokens,
      lang: () => "ko",
      fetchFn: fetchFn as unknown as typeof fetch,
    });
    await expect(api.get("/v1/admin/dashboard")).resolves.toEqual({ id: "1" });
    expect(fetchFn.mock.calls[1]?.[0]).toBe("https://api/v1/admin/auth/refresh");
    expect(fetchFn.mock.calls[2]?.[1].headers).toMatchObject({ Authorization: "Bearer t2" });
  });

  it("ends the session when the refresh is refused", async () => {
    const fetchFn = vi
      .fn<(url: string, init: RequestInit) => Promise<Response>>()
      .mockResolvedValueOnce(json(401, { code: "AUTH_REQUIRED" }))
      .mockResolvedValueOnce(json(401, { code: "REFRESH_INVALID" }));
    const onSignedOut = vi.fn();
    const tokens = createTokenStore("https://api", fetchFn as unknown as typeof fetch, memoryVault("r1"));
    const api = createApiClient({
      apiBase: "https://api",
      tokens,
      lang: () => "ko",
      fetchFn: fetchFn as unknown as typeof fetch,
      onSignedOut,
    });
    await expect(api.get("/v1/admin/dashboard")).rejects.toMatchObject({ status: 401 });
    expect(onSignedOut).toHaveBeenCalledOnce();
  });

  it("never renews on auth routes", async () => {
    const fetchFn = vi.fn(async () => json(401, { code: "INVALID_CREDENTIALS" }));
    const tokens = createTokenStore("https://api", fetchFn as unknown as typeof fetch, memoryVault("r1"));
    const api = createApiClient({
      apiBase: "https://api",
      tokens,
      lang: () => "ko",
      fetchFn: fetchFn as unknown as typeof fetch,
    });
    await expect(api.send("POST", "/v1/admin/auth/totp", { code: "1" })).rejects.toMatchObject({
      code: "INVALID_CREDENTIALS",
    });
    expect(fetchFn).toHaveBeenCalledOnce();
  });

  it("returns undefined for 204 and maps problem codes", async () => {
    const fetchFn = vi
      .fn<(url: string, init: RequestInit) => Promise<Response>>()
      .mockResolvedValueOnce(new Response(null, { status: 204 }))
      .mockResolvedValueOnce(json(412, { code: "STEP_UP_REQUIRED", detail: "x" }));
    const tokens = createTokenStore("https://api", fetchFn as unknown as typeof fetch, memoryVault("r1"));
    const api = createApiClient({
      apiBase: "https://api",
      tokens,
      lang: () => "ko",
      fetchFn: fetchFn as unknown as typeof fetch,
    });
    await expect(api.send("POST", "/v1/a")).resolves.toBeUndefined();
    const err = await api.send("POST", "/v1/b", {}).catch((e: unknown) => e);
    expect(err).toBeInstanceOf(ApiError);
    expect(errorKey(err)).toBe("err.stepUp");
  });

  it("refuses to call without an API base", async () => {
    const tokens = createTokenStore("", fetch, memoryVault());
    const api = createApiClient({ apiBase: "", tokens, lang: () => "ko" });
    await expect(api.get("/v1/admin/me")).rejects.toThrow("EXPO_PUBLIC_API_URL");
  });
});

describe("errorKey", () => {
  it("maps statuses", () => {
    expect(errorKey(new ApiError(403, "AUTH_FORBIDDEN"))).toBe("err.forbidden");
    expect(errorKey(new ApiError(404, "NOT_FOUND"))).toBe("err.notFound");
    expect(errorKey(new ApiError(409, "VERSION_CONFLICT"))).toBe("err.conflict");
    expect(errorKey(new TypeError("Network request failed"))).toBe("err.network");
    expect(errorKey(new Error("x"))).toBe("err.generic");
  });
});

describe("createApiClient renewal edge cases", () => {
  it("keeps the session on a network failure during renewal", async () => {
    const fetchFn = vi
      .fn<(url: string, init: RequestInit) => Promise<Response>>()
      .mockResolvedValueOnce(json(401, { code: "AUTH_REQUIRED" }))
      .mockRejectedValueOnce(new TypeError("Network request failed"));
    const onSignedOut = vi.fn();
    const tokens = createTokenStore("https://api", fetchFn as unknown as typeof fetch, memoryVault("r1"));
    const api = createApiClient({
      apiBase: "https://api",
      tokens,
      lang: () => "ko",
      fetchFn: fetchFn as unknown as typeof fetch,
      onSignedOut,
    });
    await expect(api.get("/v1/admin/dashboard")).rejects.toMatchObject({ status: 401 });
    expect(onSignedOut).not.toHaveBeenCalled();
  });

  it("retries with a token another call already renewed, without rotating again", async () => {
    const tokens = createTokenStore("https://api", vi.fn() as unknown as typeof fetch, memoryVault());
    tokens.set("old");
    const fetchFn = vi.fn<(url: string, init: RequestInit) => Promise<Response>>(async (_url, init) => {
      const auth = (init.headers as Record<string, string>).Authorization;
      if (auth === "Bearer old") {
        tokens.set("fresh"); // a concurrent call finished its renewal while this one was in flight
        return json(401, { code: "AUTH_REQUIRED" });
      }
      return json(200, { ok: true });
    });
    const api = createApiClient({
      apiBase: "https://api",
      tokens,
      lang: () => "ko",
      fetchFn: fetchFn as unknown as typeof fetch,
    });
    await expect(api.get("/v1/admin/me")).resolves.toEqual({ ok: true });
    expect(fetchFn.mock.calls.map((c) => c[0])).toEqual([
      "https://api/v1/admin/me",
      "https://api/v1/admin/me",
    ]);
  });
});
