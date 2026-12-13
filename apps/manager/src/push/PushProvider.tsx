import * as Notifications from "expo-notifications";
import { router } from "expo-router";
import { createContext, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from "react";
import { errorKey } from "../api/errors";
import { useT } from "../i18n";
import { pushAvailable, registerPush, setUrgentBadge, unregisterPush } from "./registration";
import { routeFromPush } from "./routes";

Notifications.setNotificationHandler({
  handleNotification: async () => ({
    shouldShowBanner: true,
    shouldShowList: true,
    shouldPlaySound: true,
    shouldSetBadge: true,
  }),
});

interface PushState {
  available: boolean;
  enabled: boolean;
  setEnabled: (on: boolean) => Promise<void>;
}

const Ctx = createContext<PushState | null>(null);

// Only the error class is logged: push tokens and API bodies stay out of device logs.
// eslint-disable-next-line no-console -- error class only, see above
const report = (what: string) => (e: unknown) => console.warn(what, errorKey(e));

const openFrom = (response: Notifications.NotificationResponse | null) => {
  if (response) router.push(routeFromPush(response.notification.request.content.data) as never);
};

/**
 * Signed-in only. Registers once on mount when permission already exists (never prompts unasked), opens the queue a
 * tapped notification points at (including the one that cold-started the app), and on sign-out (unmount) revokes the
 * token and clears the urgent badge.
 */
export function PushProvider({ children }: { children: ReactNode }) {
  const { locale } = useT();
  const localeRef = useRef(locale);
  localeRef.current = locale;
  const id = useRef<number | undefined>(undefined);
  const userOff = useRef(false);
  const [enabled, setOn] = useState(false);
  const available = pushAvailable();

  useEffect(() => {
    if (!available) return undefined;
    let cancelled = false;
    registerPush(localeRef.current, false).then((got) => {
      if (cancelled || userOff.current) {
        if (got !== undefined) unregisterPush(got).catch(report("push unregister failed"));
        return;
      }
      id.current = got;
      setOn(got !== undefined);
    }, report("push registration failed"));
    Notifications.getLastNotificationResponseAsync().then((r) => {
      if (!cancelled) openFrom(r);
    }, report("push launch lookup failed"));
    const sub = Notifications.addNotificationResponseReceivedListener(openFrom);
    return () => {
      cancelled = true;
      sub.remove();
      const current = id.current;
      id.current = undefined;
      if (current !== undefined) unregisterPush(current).catch(report("push unregister failed"));
      setUrgentBadge(0).catch(report("badge reset failed"));
    };
  }, [available]);

  const value = useMemo<PushState>(
    () => ({
      available,
      enabled,
      setEnabled: async (on) => {
        userOff.current = !on;
        if (on) {
          const got = await registerPush(localeRef.current, true);
          id.current = got;
          setOn(got !== undefined);
          return;
        }
        const current = id.current;
        id.current = undefined;
        setOn(false);
        await setUrgentBadge(0);
        if (current !== undefined) await unregisterPush(current);
      },
    }),
    [available, enabled],
  );

  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}

export function usePush(): PushState {
  const v = useContext(Ctx);
  if (!v) throw new Error("usePush outside PushProvider");
  return v;
}
