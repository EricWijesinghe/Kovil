import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from "react";
import { DEMO } from "../api/config";
import type { Me, Role, Session } from "../api/types";
import { DEMO_SESSION } from "../mock/demoSession";

interface SessionApi {
  me: Me | null;
  token: string | undefined;
  hasRole: (role: Role) => boolean;
  start: (session: Session) => void;
  end: () => void;
  setName: (name: string) => void;
}

const SessionCtx = createContext<SessionApi | null>(null);

/** Holds the signed-in user in memory. Secure token storage is a follow-up (expo-secure-store). */
export function SessionProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<Session | null>(() => (DEMO ? DEMO_SESSION : null));
  const start = useCallback((s: Session) => setSession(s), []);
  const end = useCallback(() => setSession(null), []);
  const setName = useCallback(
    (name: string) => setSession((s) => (s ? { ...s, me: { ...s.me, name } } : s)),
    [],
  );
  const value = useMemo<SessionApi>(
    () => ({
      me: session?.me ?? null,
      token: session?.accessToken,
      hasRole: (role) => session?.me.roles.includes(role) ?? false,
      start,
      end,
      setName,
    }),
    [session, start, end, setName],
  );
  return <SessionCtx.Provider value={value}>{children}</SessionCtx.Provider>;
}

export function useSession(): SessionApi {
  const ctx = useContext(SessionCtx);
  if (!ctx) throw new Error("useSession must be used inside SessionProvider");
  return ctx;
}
