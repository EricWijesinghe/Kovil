import { color, Icon, KovilLogo, Press, Txt, radius, space } from "@kovil/ui";
import { usePathname } from "expo-router";
import { useState } from "react";
import { Linking, Platform, StyleSheet, View } from "react-native";
import { useT } from "../i18n";
import { OPEN_APP_KEY, appProductLink, isMobileWeb, openAppProductId, shouldShowOpenApp } from "./pwaRules";
import { isStandalone, readItem, userAgent, writeItem } from "./webStorage";

/** Mobile-web band on a product page (prototype c-pwa-product): open the same product in the app; close hides it 7 days. */
export function OpenAppBand() {
  const { t } = useT();
  const pathname = usePathname();
  const [closed, setClosed] = useState(false);
  if (Platform.OS !== "web" || closed) return null;
  const productId = openAppProductId(pathname);
  if (!productId || !isMobileWeb(userAgent()) || isStandalone()) return null;
  if (!shouldShowOpenApp(readItem("localStorage", OPEN_APP_KEY), Date.now())) return null;

  const close = () => {
    writeItem("localStorage", OPEN_APP_KEY, String(Date.now()));
    setClosed(true);
  };

  return (
    <View style={styles.band} accessibilityRole="summary" accessibilityLabel={t("appPwa.band.title")}>
      <KovilLogo width={56} />
      <View style={styles.copy}>
        <Txt variant="body" style={styles.bold}>{t("appPwa.band.title")}</Txt>
        <Txt variant="caption" dim>{t("appPwa.band.body")}</Txt>
      </View>
      <Press onPress={() => void Linking.openURL(appProductLink(productId)).catch(() => undefined)} accessibilityRole="link" style={styles.pill}>
        <Txt variant="caption" tone={color.light.bg}>{t("appPwa.band.open")}</Txt>
      </Press>
      <Press onPress={close} accessibilityRole="button" accessibilityLabel={t("appPwa.band.close")} style={styles.close}>
        <Icon name="close" size={18} color={color.text} />
      </Press>
    </View>
  );
}

const styles = StyleSheet.create({
  band: {
    flexDirection: "row",
    alignItems: "center",
    gap: space.sm,
    paddingHorizontal: space.md,
    paddingVertical: space.sm,
    backgroundColor: color.light.bg,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: color.line,
  },
  copy: { flex: 1 },
  bold: { fontWeight: "700" },
  pill: { backgroundColor: color.text, borderRadius: radius.pill, paddingHorizontal: space.md, paddingVertical: space.xs },
  close: { width: 32, height: 32, alignItems: "center", justifyContent: "center" },
});
