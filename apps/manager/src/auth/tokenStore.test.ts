import { describe, expect, it, vi } from "vitest";
import { memoryVault } from "./refreshVault";
import { createTokenStore, NATIVE_CLIENT_HEADERS } from "./tokenStore";

const ok = (body: unknown) => new Response(JSON.stringify(body), { status: 200 });
const asFetch = (f: unknown) => f as typeof fetch;

describe("createTokenStore", () => {
  it("renews from the vault token in the body, as the native client, and stores the rotated token", async () => {
    const vault = memoryVault("r1");
    const fetchFn = vi.fn(async () => ok({ accessToken: "a", refreshToken: "r2" }));
    const store = createTokenStore("https://api", asFetch(fetchFn), vault);
    await expect(store.renew()).resolves.toBe("ok");
    const [url, init] = fetchFn.mock.calls[0] as unknown as [string, RequestInit];
    expect(url).toBe("https://api/v1/admin/auth/refresh");
    expect(init.credentials).toBe("omit");
    expect(init.headers).toMatchObject(NATIVE_CLIENT_HEADERS);
    expect(JSON.parse(String(init.body))).toEqual({ refreshToken: "r1" });
    expect(store.get()).toBe("a");
    expect(vault.peek()).toBe("r2");
  });

  it("is signed out without a network call when the vault is empty", async () => {
    const fetchFn = vi.fn();
    const store = createTokenStore("https://api", asFetch(fetchFn), memoryVault());
    await expect(store.renew()).resolves.toBe("denied");
    expect(fetchFn).not.toHaveBeenCalled();
  });

  it("shares one refresh between concurrent callers", async () => {
    const fetchFn = vi.fn(async () => ok({ accessToken: "a", refreshToken: "r2" }));
    const store = createTokenStore("https://api", asFetch(fetchFn), memoryVault("r1"));
    const [a, b] = await Promise.all([store.renew(), store.renew()]);
    expect([a, b]).toEqual(["ok", "ok"]);
    expect(fetchFn).toHaveBeenCalledOnce();
  });

  it("keeps the token and the vault on network failure or 5xx", async () => {
    const down = vi.fn(async () => {
      throw new TypeError("Network request failed");
    });
    const vault = memoryVault("r1");
    const store = createTokenStore("https://api", asFetch(down), vault);
    store.set("old");
    await expect(store.renew()).resolves.toBe("error");
    expect(store.get()).toBe("old");
    const busy = createTokenStore(
      "https://api",
      asFetch(vi.fn(async () => new Response("{}", { status: 503 }))),
      vault,
    );
    await expect(busy.renew()).resolves.toBe("error");
    expect(vault.peek()).toBe("r1");
  });

  it("wipes the token and the vault when the server refuses the refresh", async () => {
    const vault = memoryVault("r1");
    const store = createTokenStore(
      "https://api",
      asFetch(vi.fn(async () => new Response("{}", { status: 401 }))),
      vault,
    );
    store.set("old");
    await expect(store.renew()).resolves.toBe("denied");
    expect(store.get()).toBeNull();
    expect(vault.peek()).toBeNull();
  });

  it("treats a reply without a rotated refresh token as an error (never keeps a spent one silently)", async () => {
    const vault = memoryVault("r1");
    const store = createTokenStore(
      "https://api",
      asFetch(vi.fn(async () => ok({ accessToken: "a" }))),
      vault,
    );
    await expect(store.renew()).resolves.toBe("error");
    expect(store.get()).toBeNull();
  });

  it("keeps the keystore on a proxy 403 or a 400 (only 401 signs out)", async () => {
    for (const status of [400, 403]) {
      const vault = memoryVault("r1");
      const store = createTokenStore(
        "https://api",
        asFetch(vi.fn(async () => new Response("{}", { status }))),
        vault,
      );
      await expect(store.renew()).resolves.toBe("error");
      expect(vault.peek()).toBe("r1");
    }
  });

  it("never resurrects a session that ended while a renewal was in flight", async () => {
    const vault = memoryVault("r1");
    let reply: (r: Response) => void = () => undefined;
    const fetchFn = vi.fn(() => new Promise<Response>((resolve) => (reply = resolve)));
    const store = createTokenStore("https://api", asFetch(fetchFn), vault);
    const renewal = store.renew();
    await vi.waitFor(() => expect(fetchFn).toHaveBeenCalled());
    await store.end();
    reply(ok({ accessToken: "a", refreshToken: "r2" }));
    await expect(renewal).resolves.toBe("denied");
    expect(store.get()).toBeNull();
    expect(vault.peek()).toBeNull();
  });

  it("ends the session cleanly when the rotated token cannot be stored", async () => {
    const vault = memoryVault("r1");
    const failing = { ...vault, save: vi.fn(async () => Promise.reject(new Error("keychain"))) };
    const store = createTokenStore(
      "https://api",
      asFetch(vi.fn(async () => ok({ accessToken: "a", refreshToken: "r2" }))),
      failing,
    );
    await expect(store.renew()).resolves.toBe("denied");
    expect(failing.save).toHaveBeenCalledTimes(3);
    expect(store.get()).toBeNull();
    expect(vault.peek()).toBeNull();
  });

  it("starts and ends a session in memory and the vault", async () => {
    const vault = memoryVault();
    const store = createTokenStore("https://api", asFetch(vi.fn()), vault);
    await store.begin({ accessToken: "a", refreshToken: "r" });
    expect(store.get()).toBe("a");
    expect(vault.peek()).toBe("r");
    await store.end();
    expect(store.get()).toBeNull();
    expect(vault.peek()).toBeNull();
  });
});
