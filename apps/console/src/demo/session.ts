import { isConsoleRole, type Role } from "../auth/policy";

// Demo session state, kept apart from fixtures so the Shell role switcher stays light in production.
const SESSION_KEY = "kovil-demo-role";
const SIGNED_OUT_KEY = "kovil-demo-signed-out";
export const DEMO_DEFAULT_ROLE: Role = "ADMIN";

/** `?demo=ROLE` picks a role; otherwise the stored role, else ADMIN unless the visitor signed out. */
export function demoRole(): Role | null {
  const fromUrl = new URLSearchParams(window.location.search).get("demo");
  if (fromUrl !== null && isConsoleRole(fromUrl as Role)) setDemoRole(fromUrl as Role);
  const stored = sessionStorage.getItem(SESSION_KEY);
  if (stored !== null && isConsoleRole(stored as Role)) return stored as Role;
  return sessionStorage.getItem(SIGNED_OUT_KEY) === null ? DEMO_DEFAULT_ROLE : null;
}

export function setDemoRole(role: Role): void {
  sessionStorage.setItem(SESSION_KEY, role);
  sessionStorage.removeItem(SIGNED_OUT_KEY);
}

export function clearDemoRole(): void {
  sessionStorage.removeItem(SESSION_KEY);
  sessionStorage.setItem(SIGNED_OUT_KEY, "1");
}
