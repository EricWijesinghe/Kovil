import { Button, Glass, Txt, color, radius, space } from "@kovil/ui";
import { useState } from "react";
import { Pressable, View } from "react-native";
import { useT } from "../i18n";

/** English guide shown before the Korean card verification window opens (C-42, c-kr-guide). */
export function KoreanCardGuide({ busy, onContinue, onBack }: { busy: boolean; onContinue: () => void; onBack: () => void }) {
  const { t } = useT();
  const [help, setHelp] = useState(false);
  return (
    <View style={{ gap: space.md }}>
      <Txt variant="title">{t("payment.kr.title")}</Txt>
      <Glass radius={radius.lg} style={{ padding: space.md, gap: space.sm }}>
        <Txt variant="body">{t("payment.kr.step1")}</Txt>
        <Txt variant="body">{t("payment.kr.step2")}</Txt>
        <Txt variant="body">{t("payment.kr.step3")}</Txt>
      </Glass>
      <Pressable accessibilityRole="button" onPress={() => setHelp((h) => !h)} style={{ alignSelf: "flex-start" }}>
        <Txt variant="caption" tone={color.brand.onBg}>{t("payment.kr.help")}</Txt>
      </Pressable>
      {help ? <Txt variant="caption" dim accessibilityRole="text">{t("payment.kr.helpBody")}</Txt> : null}
      <Button label={t("payment.kr.continue")} kind="pay" busy={busy} disabled={busy} onPress={onContinue} />
      <Button label={t("payment.kr.back")} kind="glass" onPress={onBack} />
    </View>
  );
}
