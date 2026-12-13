import { Button, color, GlassSheet, Icon, Txt, radius, space } from "@kovil/ui";
import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from "react";
import { Platform, StyleSheet, View } from "react-native";
import { useT } from "../i18n";
import { ADD_HOME_DISMISS_KEY, VISITS_KEY, VISIT_SESSION_KEY, isMobileWeb, nextVisitCount, shouldOfferAddToHome } from "./pwaRules";
import { isStandalone, readItem, userAgent, writeItem } from "./webStorage";

/** Chrome/Edge `beforeinstallprompt` event: lets "Show me" open the browser's own install dialog. */
interface InstallPromptEvent extends Event {
  prompt: () => Promise<void>;
}

interface AddToHomeApi {
  /** Call on the order-done screen after the user's first order (c-pwa-a2hs, C-15). No-op off mobile web. */
  offerAfterFirstOrder: () => void;
}

const AddToHomeContext = createContext<AddToHomeApi>({ offerAfterFirstOrder: () => undefined });
const STEPS = [
  { icon: "share", key: "appPwa.a2hs.step1" },
  { icon: "plus", key: "appPwa.a2hs.step2" },
  { icon: "check", key: "appPwa.a2hs.step3" },
] as const;

function context(firstOrderJustPlaced: boolean, visits: number) {
  return {
    mobileWeb: isMobileWeb(userAgent()),
    standalone: isStandalone(),
    dismissed: readItem("localStorage", ADD_HOME_DISMISS_KEY) !== null,
    visits,
    firstOrderJustPlaced,
  };
}

/** Add to Home Screen sheet for the app PWA: from the second visit, and right after the first order. */
export function AddToHomeProvider({ children }: { children: ReactNode }) {
  const [open, setOpen] = useState(false);
  const installEvent = useRef<InstallPromptEvent | null>(null);
  const visits = useRef(0);

  useEffect(() => {
    if (Platform.OS !== "web") return undefined;
    const counted = readItem("sessionStorage", VISIT_SESSION_KEY) !== null;
    visits.current = nextVisitCount(readItem("localStorage", VISITS_KEY), counted);
    writeItem("localStorage", VISITS_KEY, String(visits.current));
    writeItem("sessionStorage", VISIT_SESSION_KEY, "1");
    if (!counted && shouldOfferAddToHome(context(false, visits.current))) setOpen(true);
    const onPrompt = (e: Event) => {
      e.preventDefault();
      installEvent.current = e as InstallPromptEvent;
    };
    globalThis.addEventListener?.("beforeinstallprompt", onPrompt);
    return () => globalThis.removeEventListener?.("beforeinstallprompt", onPrompt);
  }, []);

  const offerAfterFirstOrder = useCallback(() => {
    if (Platform.OS === "web" && shouldOfferAddToHome(context(true, visits.current))) setOpen(true);
  }, []);

  const later = () => {
    writeItem("localStorage", ADD_HOME_DISMISS_KEY, String(Date.now()));
    setOpen(false);
  };
  const showMe = () => {
    const event = installEvent.current;
    installEvent.current = null;
    writeItem("localStorage", ADD_HOME_DISMISS_KEY, String(Date.now()));
    setOpen(false);
    void event?.prompt().catch(() => undefined);
  };

  const api = useMemo(() => ({ offerAfterFirstOrder }), [offerAfterFirstOrder]);
  return (
    <AddToHomeContext.Provider value={api}>
      {children}
      {Platform.OS === "web" ? <AddToHomeSheet visible={open} onLater={later} onShowMe={showMe} /> : null}
    </AddToHomeContext.Provider>
  );
}

export const useAddToHome = (): AddToHomeApi => useContext(AddToHomeContext);

function AddToHomeSheet({ visible, onLater, onShowMe }: { visible: boolean; onLater: () => void; onShowMe: () => void }) {
  const { t } = useT();
  return (
    <GlassSheet visible={visible} onClose={onLater}>
      <View style={styles.sheet}>
        <Txt variant="title" accessibilityRole="header" style={styles.center}>{t("appPwa.a2hs.title")}</Txt>
        <Txt variant="body" dim style={styles.center}>{t("appPwa.a2hs.body")}</Txt>
        <View style={styles.steps}>
          {STEPS.map((s, i) => (
            <View key={s.key} style={styles.step}>
              <View style={styles.num}><Txt variant="caption">{i + 1}</Txt></View>
              <Icon name={s.icon} size={20} color={color.text} />
              <Txt variant="body" style={styles.flex}>{t(s.key)}</Txt>
            </View>
          ))}
        </View>
        <View style={styles.two}>
          <View style={styles.flex}><Button label={t("appPwa.a2hs.later")} kind="glass" onPress={onLater} /></View>
          <View style={styles.flex}><Button label={t("appPwa.a2hs.showMe")} onPress={onShowMe} /></View>
        </View>
      </View>
    </GlassSheet>
  );
}

const styles = StyleSheet.create({
  sheet: { gap: space.md, padding: space.lg },
  center: { textAlign: "center" },
  steps: { gap: space.sm, padding: space.md, borderRadius: radius.md, borderWidth: StyleSheet.hairlineWidth, borderColor: color.line },
  step: { flexDirection: "row", alignItems: "center", gap: space.sm },
  num: { width: 22, height: 22, borderRadius: radius.pill, alignItems: "center", justifyContent: "center", borderWidth: 1, borderColor: color.line },
  two: { flexDirection: "row", gap: space.sm },
  flex: { flex: 1 },
});
