import { useEffect, useState } from "react";
import { StyleSheet } from "react-native";
import { color, Press, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { getStyleSurvey } from "../api/styleSurvey";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";

/** Thin pink band (prototype c-home .sv) for members who have not finished the style quiz, also after Skip (C-14). */
export function SurveyBand() {
  const { t } = useT();
  const { token } = useSession();
  const [pending, setPending] = useState(false);
  useEffect(() => {
    if (!token) return;
    let live = true;
    // The band is optional: a failed status lookup hides it rather than blocking the home screen.
    getStyleSurvey(token)
      .then((s) => live && setPending(!s.completed))
      .catch(() => live && setPending(false));
    return () => {
      live = false;
    };
  }, [token]);
  if (!pending) return null;
  return (
    <Press onPress={() => router.push("/(shop)/style-quiz/style")} accessibilityLabel={t("quizHw.band")} style={styles.band}>
      <Txt variant="caption" tone={color.brand.onBg} style={styles.text}>{t("quizHw.band")}</Txt>
      <Txt variant="caption" tone={color.brand.onBg} style={styles.go}>{t("quizHw.bandGo")}</Txt>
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
