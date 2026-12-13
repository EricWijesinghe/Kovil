import { afterEach, describe, expect, it, vi } from "vitest";

// api/client reads the React Native global __DEV__, which node does not define.
vi.hoisted(() => {
  Object.assign(globalThis, { __DEV__: false });
});
import { ApiError } from "../api/client";
import { awaitToken, guarded, parseBridgeMessage, type Settle } from "./token";

afterEach(() => vi.useRealTimers());

const failsWith = async (p: Promise<unknown>, detail: string) => {
  const e = await p.then(() => undefined, (err: unknown) => err);
  expect(e).toBeInstanceOf(ApiError);
  expect((e as ApiError).code).toBe("TURNSTILE_FAILED");
  expect((e as ApiError).detail).toBe(detail);
};

describe("parseBridgeMessage", () => {
  it("reads the token and error shapes of the bridge contract", () => {
    expect(parseBridgeMessage(JSON.stringify({ type: "turnstile", token: "t1" }))).toEqual({ token: "t1" });
    expect(parseBridgeMessage(JSON.stringify({ type: "turnstile", error: "challenge_failed" }))).toEqual({ error: "challenge_failed" });
  });

  it("ignores foreign, malformed and empty messages", () => {
    expect(parseBridgeMessage("not json")).toBeNull();
    expect(parseBridgeMessage(JSON.stringify({ type: "other", token: "t" }))).toBeNull();
    expect(parseBridgeMessage(JSON.stringify({ type: "turnstile", token: "" }))).toBeNull();
    expect(parseBridgeMessage(JSON.stringify(null))).toBeNull();
  });
});

describe("awaitToken", () => {
  it("resolves with the first token, ignores later results and cleans up once", async () => {
    const cleanup = vi.fn();
    let settle: Settle = () => undefined;
    const p = awaitToken((s) => { settle = s; return cleanup; }, 1000);
    settle({ token: "first" });
    settle({ token: "second" });
    settle({ error: "late" });
    await expect(p).resolves.toBe("first");
    expect(cleanup).toHaveBeenCalledTimes(1);
  });

  it("rejects on a challenge error", async () => {
    const cleanup = vi.fn();
    await failsWith(awaitToken((s) => { s({ error: "challenge_failed" }); return cleanup; }, 1000), "challenge_failed");
    expect(cleanup).toHaveBeenCalledTimes(1);
  });

  it("rejects after the timeout and cleans up", async () => {
    vi.useFakeTimers();
    const cleanup = vi.fn();
    const p = awaitToken(() => cleanup, 1000);
    vi.advanceTimersByTime(1000);
    await failsWith(p, "timeout");
    expect(cleanup).toHaveBeenCalledTimes(1);
  });
});

describe("guarded", () => {
  it("fetches a fresh token for every call and never reuses one", async () => {
    let n = 0;
    const getToken = vi.fn(async () => `tok-${++n}`);
    const deps = { siteKey: async () => "site", getToken };
    const call = vi.fn(async (token: string) => token);
    await expect(guarded(deps, call)).resolves.toBe("tok-1");
    await expect(guarded(deps, call)).resolves.toBe("tok-2");
    expect(getToken).toHaveBeenCalledWith("site");
    expect(call.mock.calls.map((c) => c[0])).toEqual(["tok-1", "tok-2"]);
  });

  it("blocks the request when the site key is missing", async () => {
    const getToken = vi.fn(async () => "tok");
    const call = vi.fn(async () => "sent");
    await failsWith(guarded({ siteKey: async () => null, getToken }, call), "site_key_missing");
    await failsWith(guarded({ siteKey: async () => "  ", getToken }, call), "site_key_missing");
    expect(getToken).not.toHaveBeenCalled();
    expect(call).not.toHaveBeenCalled();
  });

  it("blocks the request when the token cannot be obtained", async () => {
    const call = vi.fn(async () => "sent");
    const getToken = () => Promise.reject(new ApiError(0, "TURNSTILE_FAILED", "timeout"));
    await failsWith(guarded({ siteKey: async () => "site", getToken }, call), "timeout");
    expect(call).not.toHaveBeenCalled();
  });

  it("blocks the request when the site key lookup fails", async () => {
    const call = vi.fn(async () => "sent");
    const siteKey = () => Promise.reject(new Error("offline"));
    await failsWith(guarded({ siteKey, getToken: async () => "tok" }, call), "config_unavailable");
    expect(call).not.toHaveBeenCalled();
  });
});
