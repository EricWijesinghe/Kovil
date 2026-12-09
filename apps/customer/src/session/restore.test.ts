import { describe, expect, it, vi } from "vitest";
import type { Session } from "../api/types";
import { restoreSession, type RefreshStore } from "./restore";

const session = (refreshToken: string | null): Session => ({
  accessToken: "access",
  refreshToken,
  me: { id: "u1", name: "Mia", locale: "en", roles: ["CUSTOMER"] },
});

function memoryStore(initial: string | null): RefreshStore & { value: () => string | null } {
  let value = initial;
  return {
    load: async () => value,
    save: async (t) => { value = t; },
    clear: async () => { value = null; },
    value: () => value,
  };
}

class Unauthorized extends Error {}
const isUnauthorized = (e: unknown) => e instanceof Unauthorized;

describe("restoreSession", () => {
  it("returns null without calling the server when nothing is stored", async () => {
    const refresh = vi.fn();
    expect(await restoreSession(memoryStore(null), refresh, isUnauthorized)).toBeNull();
    expect(refresh).not.toHaveBeenCalled();
  });

  it("rotates the stored token and keeps the new one", async () => {
    const store = memoryStore("old");
    const refresh = vi.fn(async () => session("rotated"));
    const restored = await restoreSession(store, refresh, isUnauthorized);
    expect(refresh).toHaveBeenCalledWith("old");
    expect(restored?.accessToken).toBe("access");
    expect(store.value()).toBe("rotated");
  });

  it("clears the token when the server rejects it (401)", async () => {
    const store = memoryStore("expired");
    const refresh = async () => { throw new Unauthorized("REFRESH_INVALID"); };
    expect(await restoreSession(store, refresh, isUnauthorized)).toBeNull();
    expect(store.value()).toBeNull();
  });

  it("keeps the token on a network failure so the next launch can retry", async () => {
    const store = memoryStore("kept");
    const refresh = async () => { throw new TypeError("Network request failed"); };
    expect(await restoreSession(store, refresh, isUnauthorized)).toBeNull();
    expect(store.value()).toBe("kept");
  });
});
