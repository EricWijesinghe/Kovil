import { Press, Txt, color, space } from "@kovil/ui";
import { router } from "expo-router";
import { StyleSheet } from "react-native";
import { useT } from "../i18n";

/** One-line entry to the style quiz, placed under the category circles. */
export function StyleQuizStrip() {
  const { t } = useT();
  const label = t("shop.styleQuiz");
  return (
    <Press
      onPress={() => router.push("/(shop)/style-quiz/style")}
      accessibilityLabel={label}
      style={styles.strip}
    >
      <Txt variant="bodyLg" style={styles.label}>
        {label}
      </Txt>
      <Txt variant="bodyLg" tone={color.text}>
        {"›"}
      </Txt>
    </Press>
  );
}

const styles = StyleSheet.create({
  strip: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    paddingVertical: space.md,
    paddingHorizontal: space.md,
    borderWidth: 1,
    borderColor: color.solidGlassBorder,
  },
  label: { fontWeight: "700" },
});
