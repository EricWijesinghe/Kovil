import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from "react";
import { useSession } from "../session/SessionProvider";
import { gateTarget } from "./loginGateRules";
import { LoginSheet } from "./LoginSheet";

export interface LoginGateApi {
  /**
   * Call before any guest-gated action (heart, chat, buy, write, checkout, cart). Returns true when the user is
   * signed in and the action may run now; otherwise opens the login sheet and returns false. `returnTo` is the
   * same-app path the guest lands on after the email/login screens; `onSignedIn` runs after an in-sheet social login.
   */
  requireLogin: (returnTo?: string, onSignedIn?: () => void) => boolean;
  /** Opens the sheet unconditionally (e.g. a "Sign up" button on a guest band). */
  openLoginSheet: (returnTo?: string) => void;
}

interface SheetState {
  visible: boolean;
  returnTo: string | undefined;
  onSignedIn: (() => void) | undefined;
}

const CLOSED: SheetState = { visible: false, returnTo: undefined, onSignedIn: undefined };
const LoginGateContext = createContext<LoginGateApi | null>(null);

/** One login sheet for the whole app (c-login-sheet, C-04). Mount inside SessionProvider. */
export function LoginGateProvider({ children }: { children: ReactNode }) {
  const { token } = useSession();
  const [sheet, setSheet] = useState<SheetState>(CLOSED);

  const openLoginSheet = useCallback((returnTo?: string) => {
    const target = gateTarget(undefined, returnTo);
    setSheet({ visible: true, returnTo: target.kind === "prompt" ? target.returnTo : undefined, onSignedIn: undefined });
  }, []);

  const requireLogin = useCallback(
    (returnTo?: string, onSignedIn?: () => void) => {
      const target = gateTarget(token, returnTo);
      if (target.kind === "proceed") return true;
      setSheet({ visible: true, returnTo: target.returnTo, onSignedIn });
      return false;
    },
    [token],
  );

  const api = useMemo(() => ({ requireLogin, openLoginSheet }), [requireLogin, openLoginSheet]);
  const close = useCallback(() => setSheet((s) => ({ ...s, visible: false })), []);

  return (
    <LoginGateContext.Provider value={api}>
      {children}
      <LoginSheet visible={sheet.visible} onClose={close} returnTo={sheet.returnTo} onSignedIn={sheet.onSignedIn} />
    </LoginGateContext.Provider>
  );
}

/** Shared guest gate. Usage: `const { requireLogin } = useLoginGate(); if (!requireLogin(href)) return;` */
export function useLoginGate(): LoginGateApi {
  const api = useContext(LoginGateContext);
  if (!api) throw new Error("useLoginGate must be used inside LoginGateProvider");
  return api;
}
