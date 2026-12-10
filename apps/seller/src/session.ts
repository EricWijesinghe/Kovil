export interface SellerMe {
  readonly id: string;
  readonly name: string;
  readonly locale: string;
  readonly roles: readonly string[];
}

export interface SellerSession {
  readonly accessToken: string;
  readonly refreshToken: string | null;
  readonly me: SellerMe;
}

export const SESSION_KEY = "kovil.seller.session.v1";

/** Token lives in sessionStorage: cleared when the tab closes, never sent to any other origin. */
export function loadSession(store: Storage = sessionStorage): SellerSession | null {
  const raw = store.getItem(SESSION_KEY);
  if (raw === null) return null;
  try {
    const parsed = JSON.parse(raw) as SellerSession;
    return parsed.accessToken && parsed.me?.roles ? parsed : null;
  } catch {
    store.removeItem(SESSION_KEY);
    return null;
  }
}

export function saveSession(session: SellerSession, store: Storage = sessionStorage): void {
  store.setItem(SESSION_KEY, JSON.stringify(session));
}

export function clearSession(store: Storage = sessionStorage): void {
  store.removeItem(SESSION_KEY);
}

/** Seller role only (S-scope): customers and staff without SELLER are refused at the door. */
export const isSeller = (session: SellerSession | null): boolean => session?.me.roles.includes("SELLER") === true;

/** Where a session may go: no session to login, a signed-in applicant to their 입점 status, a seller into the shell. */
export type ShellAccess = "login" | "applicant" | "seller";
export const shellAccess = (session: SellerSession | null): ShellAccess => {
  if (session === null) return "login";
  return isSeller(session) ? "seller" : "applicant";
};
