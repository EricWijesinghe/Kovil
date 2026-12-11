import { router } from "expo-router";
import { skipStyleSurvey } from "../api/styleSurvey";
import { useSession } from "../session/SessionProvider";

/** Skip on any quiz step: records the skip so Home and My keep the survey card, then leaves the quiz. */
export function useQuizSkip(): () => void {
  const { token } = useSession();
  return () => {
    const recorded = token
      ? skipStyleSurvey(token).catch((e: unknown) => console.warn("style survey skip failed", e))
      : Promise.resolve();
    void recorded.then(() => router.replace("/(shop)/(tabs)"));
  };
}
