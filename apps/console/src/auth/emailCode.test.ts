import { afterEach } from "vitest";
import { createEmailCodeApi } from "./emailCode";
import { getAccessToken, setAccessToken } from "./staffToken";

const BASE = "https://api.example.test";
const SETUP_HEADER = "X-Developer-Bootstrap-Token";

const json = (status: number, body: unknown) => new Response(JSON.stringify(body), { status });
const fetchReturning = (res: () => Response) => vi.fn(async (_url: string, _init?: RequestInit) => res());
const callOf = (fetchFn: ReturnType<typeof fetchReturning>, index = 0) => {
  const [url, init] = fetchFn.mock.calls[index] as [string, RequestInit];
  return { url, init, headers: init.headers as Record<string, string> };
};

describe("email code api", () => {
  afterEach(() => setAccessToken(null));

  it("requests a code with the Turnstile token and no cookies", async () => {
    const fetchFn = fetchReturning(() => new Response(null, { status: 202 }));
    await createEmailCodeApi(BASE, fetchFn as unknown as typeof fetch).requestCode("o@kovil.example", "ts-token");
    const { url, init } = callOf(fetchFn);
    expect(url).toBe(`${BASE}/v1/auth/otp/email`);
    expect(JSON.parse(init.body as string)).toEqual({ email: "o@kovil.example", turnstileToken: "ts-token" });
    expect(init.credentials).toBe("omit");
  });

  it("verifies with the staff first-time enrollment intent so the server never mints a customer session", async () => {
    const fetchFn = fetchReturning(() => json(200, { accessToken: "enroll-jwt", refreshToken: null }));
    await createEmailCodeApi(BASE, fetchFn as unknown as typeof fetch).verifyCode("s@kovil.example", "123456", "");
    const { url, init } = callOf(fetchFn);
    expect(url).toBe(`${BASE}/v1/auth/otp/verify`);
    expect(JSON.parse(init.body as string)).toEqual({ email: "s@kovil.example", code: "123456", staffEnrollment: true });
    expect(init.credentials).toBe("omit");
  });

  it("sends the setup header only when the setup code is filled", async () => {
    const fetchFn = fetchReturning(() => json(200, { accessToken: "enroll-jwt", refreshToken: null }));
    const api = createEmailCodeApi(BASE, fetchFn as unknown as typeof fetch);
    await api.verifyCode("o@kovil.example", "123456", "");
    await api.verifyCode("o@kovil.example", "123456", "   ");
    await api.verifyCode("o@kovil.example", "123456", "setup-value");
    expect(SETUP_HEADER in callOf(fetchFn, 0).headers).toBe(false);
    expect(SETUP_HEADER in callOf(fetchFn, 1).headers).toBe(false);
    expect(callOf(fetchFn, 2).headers[SETUP_HEADER]).toBe("setup-value");
  });

  it("classifies a session without a refresh token as enrollment-only and never adopts it", async () => {
    setAccessToken("staff-jwt");
    const fetchFn = fetchReturning(() => json(200, { accessToken: "enroll-jwt", refreshToken: null }));
    const result = await createEmailCodeApi(BASE, fetchFn as unknown as typeof fetch).verifyCode("o@kovil.example", "123456", "x");
    expect(result).toEqual({ kind: "enrollment", token: "enroll-jwt" });
    expect(getAccessToken()).toBe("staff-jwt");
    expect(callOf(fetchFn).headers.Authorization).toBeUndefined();
  });

  it("classifies a full session as a customer session", async () => {
    const fetchFn = fetchReturning(() => json(200, { accessToken: "cust-jwt", refreshToken: "r" }));
    const result = await createEmailCodeApi(BASE, fetchFn as unknown as typeof fetch).verifyCode("o@kovil.example", "123456", "");
    expect(result).toEqual({ kind: "session", token: "cust-jwt" });
  });

  it("calls TOTP setup and confirm with the explicit enrollment bearer, not the staff token", async () => {
    setAccessToken("staff-jwt");
    const fetchFn = fetchReturning(() => json(200, { secret: "S", otpauthUri: "otpauth://totp/x", codes: ["a"] }));
    const api = createEmailCodeApi(BASE, fetchFn as unknown as typeof fetch);
    await api.totpSetup("enroll-jwt");
    await api.totpConfirm("enroll-jwt", "654321");
    expect(callOf(fetchFn, 0).url).toBe(`${BASE}/v1/admin/mfa/totp/setup`);
    expect(callOf(fetchFn, 0).headers.Authorization).toBe("Bearer enroll-jwt");
    expect(callOf(fetchFn, 1).headers.Authorization).toBe("Bearer enroll-jwt");
    expect(JSON.parse(callOf(fetchFn, 1).init.body as string)).toEqual({ code: "654321" });
    expect(callOf(fetchFn, 1).init.credentials).toBe("omit");
  });

  it("maps a problem response to ApiError without echoing the body detail into the message", async () => {
    const fetchFn = fetchReturning(() => json(403, { code: "AUTH_FORBIDDEN", detail: "server text" }));
    const api = createEmailCodeApi(BASE, fetchFn as unknown as typeof fetch);
    await expect(api.verifyCode("o@kovil.example", "123456", "")).rejects.toMatchObject({ status: 403, code: "AUTH_FORBIDDEN", message: "AUTH_FORBIDDEN" });
  });

  it("reads the Turnstile site key from public config, null when blank or missing", async () => {
    const withKey = fetchReturning(() => json(200, { turnstileSiteKey: "0xSITE" }));
    const blank = fetchReturning(() => json(200, { turnstileSiteKey: " " }));
    const missing = fetchReturning(() => json(200, { turnstileSiteKey: null }));
    await expect(createEmailCodeApi(BASE, withKey as unknown as typeof fetch).turnstileSiteKey()).resolves.toBe("0xSITE");
    await expect(createEmailCodeApi(BASE, blank as unknown as typeof fetch).turnstileSiteKey()).resolves.toBeNull();
    await expect(createEmailCodeApi(BASE, missing as unknown as typeof fetch).turnstileSiteKey()).resolves.toBeNull();
    expect(callOf(withKey).url).toBe(`${BASE}/v1/config/public?audience=customer`);
  });
});
