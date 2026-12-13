import { color, Press, Txt, space } from "@kovil/ui";
import { StyleSheet } from "react-native";
import { useLoginGate } from "../auth/LoginGate";
import { useT } from "../i18n";

/** Guest home band (prototype c-home-guest .sv): sign-up 20% offer, opens the login sheet. */
export function GuestCouponBand() {
  const { t } = useT();
  const { openLoginSheet } = useLoginGate();
  return (
    <Press onPress={() => openLoginSheet("/(shop)/(tabs)")} accessibilityLabel={t("loginGate.offer")} style={styles.band}>
      <Txt variant="caption" tone={color.brand.onBg} style={styles.text}>{t("loginGate.offer")}</Txt>
      <Txt variant="caption" tone={color.brand.onBg} style={styles.go}>{t("homeHw.signUpGo")}</Txt>
    </Press>
  );
}

const styles = StyleSheet.create({
  band: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    backgroundColor: color.brand.bg,
    paddingVertical: space.sm,
    paddingHorizontal: space.md,
    borderRadius: space.sm,
  },
  text: { flex: 1 },
  go: { fontWeight: "700" },
});
