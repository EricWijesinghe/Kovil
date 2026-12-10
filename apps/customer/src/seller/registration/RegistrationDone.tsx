import { Button, GlassCard, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";

/** s-reg-done: the automatic check passed and the product is already on sale. */
export function RegistrationDone({ productId }: { productId: string }) {
  const { t } = useT();
  return (
    <GlassCard strong>
      <View style={styles.body}>
        <Txt variant="title">{t("seller.reg.done.title")}</Txt>
        <Txt dim>{t("seller.reg.done.body")}</Txt>
        <View style={styles.actions}>
          <Button label={t("seller.reg.done.toProducts")} kind="glass" onPress={() => router.replace("/(seller)/products")} />
          <Button label={t("seller.reg.done.viewConsumer")} onPress={() => router.push(`/product/${productId}`)} />
        </View>
      </View>
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  body: { gap: space.md, alignItems: "flex-start" },
  actions: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
