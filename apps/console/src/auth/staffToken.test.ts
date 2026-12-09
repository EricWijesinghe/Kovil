import { afterEach, describe, expect, it, vi } from "vitest";
import { getAccessToken, renewAccessToken, setAccessToken } from "./staffToken";

const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });

describe("renewAccessToken", () => {
  afterEach(() => setAccessToken(null));

  it("stores the new access token from the refresh cookie", async () => {
    const fetchFn = vi.fn(async () => json({ accessToken: "a-1", refreshToken: null }));

    await expect(renewAccessToken("https://api.test", fetchFn as unknown as typeof fetch)).resolves.toBe(true);

    expect(getAccessToken()).toBe("a-1");
    expect(fetchFn).toHaveBeenCalledWith(
      "https://api.test/v1/admin/auth/refresh",
      expect.objectContaining({ method: "POST", credentials: "include" }),
    );
  });

  it("clears the token when the cookie is missing or expired", async () => {
    setAccessToken("stale");
    const fetchFn = vi.fn(async () => json({ code: "REFRESH_INVALID" }, 401));

    await expect(renewAccessToken("https://api.test", fetchFn as unknown as typeof fetch)).resolves.toBe(false);

    expect(getAccessToken()).toBeNull();
  });

  it("shares one request between concurrent callers", async () => {
    const fetchFn = vi.fn(async () => json({ accessToken: "a-2" }));
    const first = renewAccessToken("https://api.test", fetchFn as unknown as typeof fetch);
    const second = renewAccessToken("https://api.test", fetchFn as unknown as typeof fetch);

    await expect(Promise.all([first, second])).resolves.toEqual([true, true]);
    expect(fetchFn).toHaveBeenCalledTimes(1);
  });
});
