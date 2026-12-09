import { useEffect } from "react";
import { View } from "react-native";
import { useRouter } from "expo-router";
import { KovilLogo, color } from "@kovil/ui";
import { readStoredLocale } from "../src/i18n/localeChoice";

// Splash ceiling from the design spec (c-splash): black screen with the logo, under 1 second.
const SPLASH_MS = 800;

/** Black splash, then first run (no stored language choice) goes to language selection; otherwise the shop. */
export default function Index() {
  const router = useRouter();
  const next = readStoredLocale() ? "/(shop)/(tabs)" : "/(onboarding)/language";
  useEffect(() => {
    const id = setTimeout(() => router.replace(next), SPLASH_MS);
    return () => clearTimeout(id);
  }, [router, next]);
  return (
    <View style={{ flex: 1, backgroundColor: color.ink, alignItems: "center", justifyContent: "center" }}>
      <KovilLogo variant="inverse" width={180} />
    </View>
  );
}
