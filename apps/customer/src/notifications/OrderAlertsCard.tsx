import { Button, Icon, Txt, color, radius, space } from "@kovil/ui";
import { useState } from "react";
import { Platform, StyleSheet, View } from "react-native";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { turnOnOrderAlerts } from "./orderAlerts";

/** In-app reason shown before the system permission dialog (C-15). Web gets the add-to-home-screen steps instead. */
export function OrderAlertsCard({ onDone }: { onDone: () => void }) {
  const { t, locale } = useT();
  const { token } = useSession();
  const [busy, setBusy] = useState(false);
  if (Platform.OS === "web") {
    return (
      <View style={styles.card} accessibilityRole="alert">
        <Txt variant="bodyLg" style={styles.title}>{t("pwa.install.title")}</Txt>
        <Txt variant="caption" dim>{t("pwa.install.body")}</Txt>
        <Txt variant="caption">{`1. ${t("pwa.install.step1")}`}</Txt>
        <Txt variant="caption">{`2. ${t("pwa.install.step2")}`}</Txt>
        <Txt variant="caption">{`3. ${t("pwa.install.step3")}`}</Txt>
        <Button label={t("orderAlerts.later")} kind="glass" onPress={onDone} />
      </View>
    );
  }
  const turnOn = () => {
    if (!token || busy) return;
    setBusy(true);
    turnOnOrderAlerts(token, locale)
      .catch(() => false)
      .finally(onDone);
  };
  return (
    <View style={styles.card} accessibilityRole="alert">
      <Icon name="bell" size={22} color={color.text} />
      <Txt variant="bodyLg" style={styles.title}>{t("orderAlerts.title")}</Txt>
      <Txt variant="caption" dim>{t("orderAlerts.body")}</Txt>
      <Button label={t("orderAlerts.on")} onPress={turnOn} />
      <Button label={t("orderAlerts.later")} kind="glass" onPress={onDone} />
    </View>
  );
}

const styles = StyleSheet.create({
  card: { gap: space.sm, padding: space.md, borderRadius: radius.lg, borderWidth: 1, borderColor: color.solidGlassBorder },
  title: { fontWeight: "700" },
});
