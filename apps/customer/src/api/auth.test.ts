import { describe, expect, it, vi } from "vitest";

const mocks = vi.hoisted(() => {
  Object.assign(globalThis, { __DEV__: false });
  process.env.EXPO_PUBLIC_API_URL = "https://api.test";
  let n = 0;
  return {
    apiRequest: vi.fn(async () => undefined),
    withTurnstile: vi.fn((call: (token: string) => Promise<unknown>) => call(`tok-${++n}`)),
  };
});
vi.mock("./client", () => ({ apiRequest: mocks.apiRequest }));
vi.mock("../turnstile", () => ({ withTurnstile: mocks.withTurnstile }));
import { requestEmailOtp, requestPhoneOtp, signInWithPassword, signUpWithPassword } from "./auth";

const consents = { terms: true, privacy: true, marketing: false, termsVersion: "v1" };

describe("bot-checked auth calls", () => {
  it("send a fresh turnstileToken in the body of every guarded endpoint", async () => {
    await signInWithPassword("a@b.co", "pw");
    await signUpWithPassword({ email: "a@b.co", password: "pw", name: "A", birthDate: "2000-01-01", consents });
    await requestEmailOtp("a@b.co");
    await requestPhoneOtp("01012345678");

    const sent = mocks.apiRequest.mock.calls as unknown as [string, { body: { turnstileToken?: string } }][];
    expect(sent.map(([path]) => path)).toEqual([
      "/v1/auth/password/sign-in",
      "/v1/auth/password/sign-up",
      "/v1/auth/otp/email",
      "/v1/auth/otp/phone",
    ]);
    expect(sent.map(([, opts]) => opts.body.turnstileToken)).toEqual(["tok-1", "tok-2", "tok-3", "tok-4"]);
  });
});
