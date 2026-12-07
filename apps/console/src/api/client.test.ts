import { ApiError, createApiClient, toApiError } from "./client";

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
