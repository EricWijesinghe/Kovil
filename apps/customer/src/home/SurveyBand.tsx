import { useEffect, useState } from "react";
import { StyleSheet } from "react-native";
import { color, Press, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { getStyleSurvey } from "../api/styleSurvey";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";

/** Thin pink band for members who have not finished the style survey (its welcome coupon is the pink role). */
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
    <Press onPress={() => router.push("/(shop)/style-quiz/style")} accessibilityLabel={t("home.surveyBand.body")} style={styles.band}>
      <Txt variant="caption" tone={color.brand.onBg} style={styles.text}>{t("home.surveyBand.body")}</Txt>
    </Press>
  );
}

const styles = StyleSheet.create({
  band: { backgroundColor: color.brand.bg, paddingVertical: space.xs, paddingHorizontal: space.md, borderRadius: space.sm },
  text: { fontWeight: "700" },
});
