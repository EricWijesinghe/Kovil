import { Button, GlassCard, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { useT } from "../i18n";

/** C-08: under-14 sign-up is blocked; the user keeps browsing as a guest. */
export function AgeBlock() {
  const { t } = useT();
  return (
    <GlassCard strong style={{ padding: space.xl, gap: space.md }}>
      <Txt variant="title">{t("auth.age.title")}</Txt>
      <Txt dim>{t("auth.age.body")}</Txt>
      <Button label={t("auth.age.keepBrowsing")} onPress={() => router.replace("/(shop)/(tabs)/home")} />
    </GlassCard>
  );
}
