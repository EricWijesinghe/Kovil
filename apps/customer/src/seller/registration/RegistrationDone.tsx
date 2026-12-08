import { Button, GlassCard, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";

/** s-reg-done: the draft was submitted. Review decides exposure, so the copy says "submitted", not "live". */
export function RegistrationDone() {
  const { t } = useT();
  return (
    <GlassCard strong>
      <View style={styles.body}>
        <Txt variant="title">{t("seller.reg.done.title")}</Txt>
        <Txt dim>{t("seller.reg.done.body")}</Txt>
        <Button label={t("seller.reg.done.toProducts")} onPress={() => router.replace("/(seller)/products")} />
      </View>
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  body: { gap: space.md, alignItems: "flex-start" },
});
