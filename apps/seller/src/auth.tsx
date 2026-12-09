import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from "react";
import { signIn as requestSignIn } from "./api";
import { clearSession, isSeller, loadSession, saveSession, type SellerSession } from "./session";

interface AuthValue {
  readonly session: SellerSession | null;
  readonly signIn: (email: string, password: string) => Promise<void>;
  readonly signOut: () => void;
}

const AuthContext = createContext<AuthValue | null>(null);

export function AuthProvider({ children }: { readonly children: ReactNode }) {
  const [session, setSession] = useState<SellerSession | null>(() => loadSession());

  const signIn = useCallback(async (email: string, password: string) => {
    const next = await requestSignIn(email, password);
    if (!isSeller(next)) throw new Error("NOT_SELLER");
    saveSession(next);
    setSession(next);
  }, []);

  const signOut = useCallback(() => {
    clearSession();
    setSession(null);
  }, []);

  const value = useMemo(() => ({ session, signIn, signOut }), [session, signIn, signOut]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthValue {
  const value = useContext(AuthContext);
  if (value === null) throw new Error("useAuth must be used inside AuthProvider");
  return value;
}
