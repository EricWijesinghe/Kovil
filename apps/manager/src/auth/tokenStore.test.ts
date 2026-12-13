import { describe, expect, it, vi } from "vitest";
import { createTokenStore } from "./tokenStore";

describe("createTokenStore", () => {
  it("shares one refresh between concurrent callers", async () => {
    const fetchFn = vi.fn(async () => new Response(JSON.stringify({ accessToken: "a" }), { status: 200 }));
    const store = createTokenStore("https://api", fetchFn as unknown as typeof fetch);
    const [a, b] = await Promise.all([store.renew(), store.renew()]);
    expect([a, b]).toEqual(["ok", "ok"]);
    expect(fetchFn).toHaveBeenCalledOnce();
    expect(store.get()).toBe("a");
  });

  it("reports a network failure as retryable and keeps the token", async () => {
    const down = vi.fn(async () => {
      throw new TypeError("Network request failed");
    });
    const store = createTokenStore("https://api", down as unknown as typeof fetch);
    store.set("old");
    await expect(store.renew()).resolves.toBe("error");
    expect(store.get()).toBe("old");
  });

  it("treats 5xx as retryable and 401 as signed out", async () => {
    const res = (status: number) => vi.fn(async () => new Response("{}", { status }));
    await expect(createTokenStore("https://api", res(503) as unknown as typeof fetch).renew()).resolves.toBe(
      "error",
    );
    const store = createTokenStore("https://api", res(401) as unknown as typeof fetch);
    store.set("old");
    await expect(store.renew()).resolves.toBe("denied");
    expect(store.get()).toBeNull();
  });
});
