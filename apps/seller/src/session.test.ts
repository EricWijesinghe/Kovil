import { describe, expect, it } from "vitest";
import { clearSession, isSeller, loadSession, saveSession, SESSION_KEY, shellAccess, type SellerSession } from "./session";

const session: SellerSession = {
  accessToken: "t",
  refreshToken: null,
  me: { id: "u1", name: "Seller", locale: "ko", roles: ["CUSTOMER", "SELLER"] },
};

const memoryStore = (): Storage => {
  const data = new Map<string, string>();
  return {
    getItem: (k: string) => data.get(k) ?? null,
    setItem: (k: string, v: string) => void data.set(k, v),
    removeItem: (k: string) => void data.delete(k),
    clear: () => data.clear(),
    key: () => null,
    get length() {
      return data.size;
    },
  } as Storage;
};

describe("seller session", () => {
  it("round-trips a session and clears it", () => {
    const store = memoryStore();

    saveSession(session, store);
    expect(loadSession(store)).toEqual(session);

    clearSession(store);
    expect(loadSession(store)).toBeNull();
  });

  it("drops a corrupt stored session instead of throwing", () => {
    const store = memoryStore();
    store.setItem(SESSION_KEY, "{not json");

    expect(loadSession(store)).toBeNull();
    expect(store.getItem(SESSION_KEY)).toBeNull();
  });

  it("admits only accounts with the SELLER role", () => {
    const customer = { ...session, me: { ...session.me, roles: ["CUSTOMER"] } };

    expect(isSeller(session)).toBe(true);
    expect(isSeller(customer)).toBe(false);
    expect(isSeller(null)).toBe(false);
  });
});

describe("shellAccess", () => {
  it("sends no session to login, an applicant to status, and a seller into the shell", () => {
    const applicant = { ...session, me: { ...session.me, roles: ["CUSTOMER"] } };
    expect(shellAccess(null)).toBe("login");
    expect(shellAccess(applicant)).toBe("applicant");
    expect(shellAccess(session)).toBe("seller");
  });
});
