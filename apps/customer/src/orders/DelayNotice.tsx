import { Button, GlassCard, Icon, Txt, color } from "@kovil/ui";
import { router } from "expo-router";
import { StyleSheet, View } from "react-native";
import { useT } from "../i18n";

/** Shipping-delay notice above a late seller split, with a shortcut to ask the seller (c-order-delayed). */
export function DelayNotice({ orderId }: { orderId: string }) {
  const { t } = useT();
  return (
    <GlassCard>
      <View style={styles.head}>
        <Icon name="bell" size={20} color={color.text} />
        <View style={styles.text}>
          <Txt variant="bodyLg">{t("order.delay.title")}</Txt>
          <Txt variant="caption" dim>{t("order.delay.body")}</Txt>
        </View>
      </View>
      <Button
        label={t("order.delay.askSeller")}
        kind="glass"
        onPress={() => router.push({ pathname: "/(shop)/support/new", params: { orderId } })}
      />
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  head: { flexDirection: "row", alignItems: "center", gap: 12 },
  text: { flex: 1, gap: 2 },
});
