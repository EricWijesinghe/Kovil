import { GlassCard, Press, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { getStyleSurvey, type StyleSurveyStatus } from "../api/styleSurvey";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { surveyCardTitleKey, surveyCardVisible } from "./surveyCardRules";

/** Loads the signed-in member's survey status. Guests and failed loads yield null (card hidden). */
export function useStyleSurveyStatus(token: string | null | undefined): StyleSurveyStatus | null {
  const [status, setStatus] = useState<StyleSurveyStatus | null>(null);
  useEffect(() => {
    if (!token) {
      setStatus(null);
      return undefined;
    }
    let live = true;
    getStyleSurvey(token).then(
      (value) => {
        if (live) setStatus(value);
      },
      (e: unknown) => {
        console.warn("style survey status failed", e);
        if (live) setStatus(null);
      },
    );
    return () => {
      live = false;
    };
  }, [token]);
  return status;
}

/** Home and My band that opens the style survey until the member completes it (C-14). */
export function SurveyCard() {
  const { t } = useT();
  const { token } = useSession();
  const status = useStyleSurveyStatus(token);
  if (!status || !surveyCardVisible(status)) return null;
  const titleKey = surveyCardTitleKey(status);
  return (
    <Press onPress={() => router.push("/(shop)/style-quiz/style")} accessibilityRole="button" accessibilityLabel={t(titleKey)}>
      <GlassCard>
        <Txt variant="bodyLg">{t(titleKey)}</Txt>
        <Txt variant="caption" dim>{t("survey.card.body")}</Txt>
      </GlassCard>
    </Press>
  );
}
