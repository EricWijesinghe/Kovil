import { router } from "expo-router";
import { skipStyleSurvey } from "../api/styleSurvey";
import { useSession } from "../session/SessionProvider";

/** Skip on any quiz step (C-14): records the skip so Home and My keep the quiz band, then goes home. */
export function useQuizSkip(): () => void {
  const { token } = useSession();
  return () => {
    // A failed record only means the band shows without the resume state; leaving the quiz is never blocked.
    const recorded = token ? skipStyleSurvey(token).catch(() => undefined) : Promise.resolve();
    void recorded.then(() => router.replace("/(shop)/(tabs)"));
  };
}
