import { Button, Txt, color, radius, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useT } from "../i18n";
import { KR_GUIDE_STEPS } from "./krGuide";

/** c-kr-guide: before the Korean verification window, the four things to tap, Korean label first as it appears there. */
export function KoreanPayGuide({ busy, onContinue }: { busy: boolean; onContinue: () => void }) {
  const { t } = useT();
  return (
    <View style={{ gap: space.md }}>
      <Txt variant="bodyLg" style={styles.header} accessibilityRole="header">{t("payment.krGuide.header")}</Txt>
      <View style={{ gap: 4 }}>
        <Txt variant="title">{t("payment.krGuide.title")}</Txt>
        <Txt variant="body" dim>{t("payment.krGuide.sub")}</Txt>
      </View>
      {KR_GUIDE_STEPS.map((step) => (
        <View key={step.n} style={styles.step}>
          <View style={styles.num}>
            <Txt variant="caption" tone={color.light.bg} style={{ fontWeight: "700" }}>{String(step.n)}</Txt>
          </View>
          <View style={{ flex: 1, gap: 2 }}>
            <Txt variant="caption" dim>{step.kr}</Txt>
            <Txt variant="bodyLg">{t(step.labelKey)}</Txt>
            <Txt variant="caption" dim>{t(step.hintKey)}</Txt>
          </View>
        </View>
      ))}
      <Button label={t("payment.krGuide.continue")} kind="pay" busy={busy} disabled={busy} onPress={onContinue} />
    </View>
  );
}

const styles = StyleSheet.create({
  header: { textAlign: "center", fontSize: 17, fontWeight: "700" },
  step: {
    flexDirection: "row",
    gap: space.md,
    padding: space.md,
    borderRadius: radius.lg,
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: color.line,
    backgroundColor: color.light.bg,
  },
  num: { width: 24, height: 24, borderRadius: 12, backgroundColor: color.text, alignItems: "center", justifyContent: "center" },
});
