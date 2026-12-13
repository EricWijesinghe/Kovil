import { useQueryClient, type QueryClient } from "@tanstack/react-query";
import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import type { Me } from "../api/staff";
import { onSignedOut, staffApi, tokens } from "../services";
import { getTurnstileToken } from "../turnstile/bridge";
import { stepUpPrompts } from "./stepUpPrompt";
import {
  endSession,
  finishSignIn,
  restoreSession,
  startSignIn,
  type ChallengeStep,
  type SignInDeps,
} from "./signIn";

export type SessionState =
  | { kind: "loading" }
  | { kind: "error"; error: unknown }
  | { kind: "signedOut" }
  | { kind: "signedIn"; me: Me };

interface Session {
  state: SessionState;
  start: (email: string) => Promise<ChallengeStep>;
  finish: (challengeId: string, code: string) => Promise<void>;
  signOut: () => Promise<void>;
  retry: () => void;
}

const deps: SignInDeps = {
  turnstileSiteKey: () => staffApi.turnstileSiteKey(),
  turnstileToken: () => getTurnstileToken(),
  challenge: (email, token) => staffApi.challenge(email, token),
  totpVerify: (id, code) => staffApi.totpVerify(id, code),
  renew: () => tokens.renew(),
  me: () => staffApi.me(),
  logout: () => staffApi.logout(),
};

const Ctx = createContext<Session | null>(null);

/** Nothing of the old session may survive: an open step-up sheet, in-flight queries or cached staff data. */
function dropSessionState(qc: QueryClient) {
  stepUpPrompts.get()?.cancel();
  void tokens.end().catch(() => undefined);
  void qc.cancelQueries();
  qc.clear();
}

export function SessionProvider({ children }: { children: ReactNode }) {
  const qc = useQueryClient();
  const [state, setState] = useState<SessionState>({ kind: "loading" });

  const restore = useCallback(() => {
    setState({ kind: "loading" });
    restoreSession(deps).then(
      (me) => setState(me ? { kind: "signedIn", me } : { kind: "signedOut" }),
      (error: unknown) => setState({ kind: "error", error }),
    );
  }, []);

  useEffect(restore, [restore]);
  // A failed silent renewal anywhere ends the session: drop cached staff data with it.
  useEffect(
    () =>
      onSignedOut(() => {
        dropSessionState(qc);
        setState({ kind: "signedOut" });
      }),
    [qc],
  );

  const value = useMemo<Session>(
    () => ({
      state,
      start: (email) => startSignIn(deps, email),
      finish: async (challengeId, code) => {
        const me = await finishSignIn(deps, challengeId, code);
        setState({ kind: "signedIn", me });
      },
      signOut: async () => {
        // Server-side revoke first; if the API is unreachable the error reaches the caller and the session stays.
        await endSession(deps);
        dropSessionState(qc);
        setState({ kind: "signedOut" });
      },
      retry: restore,
    }),
    [state, qc, restore],
  );

  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}

export function useSession(): Session {
  const v = useContext(Ctx);
  if (!v) throw new Error("useSession outside SessionProvider");
  return v;
}

/** Signed-in staff user; only call under the signed-in tree. */
export function useMe(): Me {
  const { state } = useSession();
  if (state.kind !== "signedIn") throw new Error("useMe while signed out");
  return state.me;
}
