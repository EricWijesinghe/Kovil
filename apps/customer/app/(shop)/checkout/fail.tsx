import { Button, Screen, Txt, color, radius, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router, useLocalSearchParams } from "expo-router";
import { StyleSheet, View } from "react-native";
import { useT } from "../../../src/i18n";
import { FAIL_ALTERNATIVES, failReason, otherReasons } from "../../../src/payment/failReason";

/**
 * c-pay-fail (C-43, IR 고-07). Toss fail redirect (GET /v1/payments/fail is the server leg, which puts the order's
 * lines back in the cart). Shows the PG reason translated, other likely reasons, and another card / Korean card / bank.
 */
export default function CheckoutFailScreen() {
  const { t } = useT();
  const { code } = useLocalSearchParams<{ code?: string }>();
  const reason = failReason(code);
  const others = otherReasons(reason);
  return (
    <Screen>
      <View style={{ alignItems: "center", gap: space.sm }}>
        <Ionicons name="alert-circle-outline" size={40} color={color.danger} />
        <Txt variant="title" accessibilityRole="alert" style={{ textAlign: "center" }}>{t("payment.fail.title")}</Txt>
      </View>
      <View style={styles.why}>
        <Txt variant="bodyLg">{t(`payment.fail.reason.${reason}`)}</Txt>
        <Txt variant="body" dim>{t(`payment.fail.reason.${reason}Body`)}</Txt>
      </View>
      <View style={[styles.why, styles.grey]}>
        <Txt variant="caption" dim>{t("payment.fail.otherTitle")}</Txt>
        <Txt variant="caption">{others.map((r) => t(`payment.fail.reason.${r}`).replace(/\.$/, "")).join(" · ")}</Txt>
      </View>
      <Txt variant="caption" dim>{t("payment.fail.kept")}</Txt>
      {FAIL_ALTERNATIVES.map((method, i) => (
        <Button
          key={method}
          label={t(`payment.fail.retry.${method}`)}
          kind={i === 0 ? "primary" : "glass"}
          onPress={() => router.replace({ pathname: "/(shop)/checkout", params: { method } })}
        />
      ))}
      <Button label={t("order.backToCart")} kind="glass" onPress={() => router.replace("/(shop)/(tabs)/cart")} />
    </Screen>
  );
}

const styles = StyleSheet.create({
  why: { gap: 4, padding: space.md, borderRadius: radius.lg, borderWidth: StyleSheet.hairlineWidth, borderColor: color.line },
  grey: { backgroundColor: color.light.paper },
});
