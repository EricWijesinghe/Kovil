import { Redirect } from "expo-router";
import { readStoredLocale } from "../src/i18n/localeChoice";

/** First run (no stored language choice) goes to language selection; otherwise straight to the shop. */
export default function Index() {
  return <Redirect href={readStoredLocale() ? "/(shop)/(tabs)" : "/(onboarding)/language"} />;
}
