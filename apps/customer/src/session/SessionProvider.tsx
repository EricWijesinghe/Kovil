import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { refreshSession } from "../api/auth";
import { ApiError } from "../api/client";
import { DEMO, USE_MOCK } from "../api/config";
import type { Me, Role, Session } from "../api/types";
import { DEMO_SESSION } from "../mock/demoSession";
import { refreshStore } from "./refreshStore";
import { restoreSession } from "./restore";

interface SessionApi {
  me: Me | null;
  token: string | undefined;
  hasRole: (role: Role) => boolean;
  start: (session: Session) => void;
  end: () => void;
  setName: (name: string) => void;
  setNationality: (code: string | null) => void;
}

const SessionCtx = createContext<SessionApi | null>(null);

/** Signed-in user in memory; the refresh token persists (P0-8) so a reload restores the session. */
export function SessionProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<Session | null>(() => (DEMO ? DEMO_SESSION : null));
  // Dev mock and demo never restore; a real build waits for the stored token before routes can redirect guests.
  const [ready, setReady] = useState(DEMO || USE_MOCK);

  useEffect(() => {
    if (ready) return;
    let alive = true;
    void restoreSession(refreshStore, refreshSession, (e) => e instanceof ApiError && e.status === 401)
      .then((restored) => {
        if (alive && restored) setSession(restored);
      })
      .finally(() => {
        if (alive) setReady(true);
      });
    return () => {
      alive = false;
    };
  }, [ready]);

  const start = useCallback((s: Session) => {
    setSession(s);
    if (s.refreshToken) void refreshStore.save(s.refreshToken);
  }, []);
  const end = useCallback(() => {
    setSession(null);
    void refreshStore.clear();
  }, []);
  const setName = useCallback((name: string) => setSession((s) => (s ? { ...s, me: { ...s.me, name } } : s)), []);
  const setNationality = useCallback(
    (nationality: string | null) => setSession((s) => (s ? { ...s, me: { ...s.me, nationality } } : s)),
    [],
  );
  const value = useMemo<SessionApi>(() => ({
    me: session?.me ?? null,
    token: session?.accessToken,
    hasRole: (role) => session?.me.roles.includes(role) ?? false,
    start,
    end,
    setName,
    setNationality,
  }), [session, start, end, setName, setNationality]);
  if (!ready) return null;
  return <SessionCtx.Provider value={value}>{children}</SessionCtx.Provider>;
}

export function useSession(): SessionApi {
  const ctx = useContext(SessionCtx);
  if (!ctx) throw new Error("useSession must be used inside SessionProvider");
  return ctx;
}
