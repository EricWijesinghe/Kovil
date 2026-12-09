import { Icon, Press, Txt, color, radius, space } from "@kovil/ui";
import { router, useFocusEffect } from "expo-router";
import { useCallback, useState } from "react";
import { StyleSheet } from "react-native";
import { getStyleSurvey } from "../api/styleSurvey";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { surveyBandKind } from "./bandRules";

/** Thin band on Home and My: sign-up coupon for guests, unfinished style survey for members. */
export function SurveyBand() {
  const { t } = useT();
  const { token } = useSession();
  const [completed, setCompleted] = useState<boolean>();
  useFocusEffect(
    useCallback(() => {
      if (!token) return undefined;
      let live = true;
      getStyleSurvey(token).then(
        (s) => { if (live) setCompleted(s.completed); },
        () => undefined,
      );
      return () => { live = false; };
    }, [token]),
  );
  const kind = surveyBandKind(token, completed);
  if (!kind) return null;
  const onPress = () => router.push(kind === "guest" ? "/(auth)/sign-in" : "/(shop)/style-quiz/style");
  return (
    <Press onPress={onPress} accessibilityRole="button" accessibilityLabel={t(`survey.band.${kind}`)} style={styles.band}>
      <Txt variant="bodyLg" style={styles.text}>{t(`survey.band.${kind}`)}</Txt>
      <Icon name="chevron" size={16} color={color.savings.text} />
    </Press>
  );
}

const styles = StyleSheet.create({
  band: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    backgroundColor: color.savings.bg,
    borderRadius: radius.sm,
    paddingVertical: space.sm,
    paddingHorizontal: space.md,
  },
  text: { color: color.savings.text, flex: 1 },
});
