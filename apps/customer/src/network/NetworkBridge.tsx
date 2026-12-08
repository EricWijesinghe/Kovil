import { useCallback, useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { Button, Glass, Txt, color, space } from "@kovil/ui";
import { useT } from "../i18n";
import { browserConnectivity, readOnline, subscribeOnline } from "./online";

// Registers the web shell worker once and shows the offline state while the browser reports no connection.
export function NetworkBridge() {
  const { t } = useT();
  const [online, setOnline] = useState(() => readOnline(browserConnectivity()));
  const recheck = useCallback(() => setOnline(readOnline(browserConnectivity())), []);

  useEffect(() => {
    const source = browserConnectivity();
    if (!source) return;
    const stop = subscribeOnline(source, setOnline);
    const nav = (globalThis as { navigator?: { serviceWorker?: { register(url: string): Promise<unknown> } } }).navigator;
    nav?.serviceWorker?.register("/sw.js").catch((err: unknown) => {
      console.warn("service worker registration failed", err);
    });
    return stop;
  }, []);

  if (online) return null;
  return (
    <View style={styles.overlay} accessibilityRole="alert">
      <Glass style={styles.card}>
        <Txt style={styles.center}>{t("offline.title")}</Txt>
        <Txt dim style={styles.center}>{t("offline.body")}</Txt>
        <Button label={t("offline.retry")} kind="glass" icon="refresh" onPress={recheck} />
      </Glass>
    </View>
  );
}

const styles = StyleSheet.create({
  overlay: { ...StyleSheet.absoluteFillObject, justifyContent: "center", padding: space.xl, backgroundColor: color.ink, zIndex: 100 },
  card: { padding: space.xl, gap: space.md, alignItems: "center" },
  center: { textAlign: "center" },
});
