import { Button, Glass, Txt, radius, space } from "@kovil/ui";
import { View } from "react-native";
import { useT } from "../i18n";

const STEPS = [1, 2, 3, 4] as const;

/** English guide shown before the Korean PG identity step opens (C-42). Explains what to tap; the PG screen itself is the PG's. */
export function KoreanPaymentGuide({ onContinue, onBack }: { onContinue: () => void; onBack: () => void }) {
  const { t } = useT();
  return (
    <View style={{ gap: space.md }}>
      <Txt variant="title">{t("payment.kr.title")}</Txt>
      <Txt variant="bodyLg">{t("payment.kr.heading")}</Txt>
      <Txt dim>{t("payment.kr.sub")}</Txt>
      <Glass radius={radius.lg} style={{ padding: space.md, gap: space.sm }} accessibilityRole="list">
        {STEPS.map((n) => (
          <View key={n} style={{ flexDirection: "row", gap: space.sm }} accessibilityRole="listitem">
            <Txt variant="bodyLg">{String(n)}</Txt>
            <View style={{ flex: 1, gap: 2 }}>
              <Txt variant="caption" dim>{t(`payment.kr.step${n}.ko`)}</Txt>
              <Txt variant="body">{t(`payment.kr.step${n}.en`)}</Txt>
              <Txt variant="caption" dim>{t(`payment.kr.step${n}.hint`)}</Txt>
            </View>
          </View>
        ))}
      </Glass>
      <Button label={t("payment.kr.continue")} kind="pay" onPress={onContinue} />
      <Button label={t("payment.kr.back")} kind="glass" onPress={onBack} />
    </View>
  );
}
