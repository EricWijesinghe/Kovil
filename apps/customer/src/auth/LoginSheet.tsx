import { usePathname } from "expo-router";
import { createContext, lazy, Suspense, useCallback, useContext, useMemo, useState, type ReactNode } from "react";

const LoginSheetView = lazy(() => import("./LoginSheetView"));

type OpenSheet = (returnTo?: string) => void;

const LoginSheetCtx = createContext<OpenSheet | null>(null);

/** Hosts the bottom login sheet once for the app; any screen opens it through useLoginGate (C-04). */
export function LoginSheetProvider({ children }: { children: ReactNode }) {
  const [target, setTarget] = useState<string | null>(null);
  const open = useCallback((returnTo?: string) => setTarget(returnTo ?? "/"), []);
  const value = useMemo(() => open, [open]);
  return (
    <LoginSheetCtx.Provider value={value}>
      {children}
      {target === null ? null : (
        <Suspense fallback={null}>
          <LoginSheetView target={target} onClose={() => setTarget(null)} />
        </Suspense>
      )}
    </LoginSheetCtx.Provider>
  );
}

/** Returns `requireLogin(returnTo?)`. Without an argument the current route is the return target. */
export function useLoginGate(): OpenSheet {
  const open = useContext(LoginSheetCtx);
  const pathname = usePathname();
  const requireLogin = useCallback((returnTo?: string) => open?.(returnTo ?? pathname), [open, pathname]);
  if (!open) throw new Error("useLoginGate must be used inside LoginSheetProvider");
  return requireLogin;
}

