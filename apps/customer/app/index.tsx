import { useEffect } from "react";
import { View } from "react-native";
import { useRouter } from "expo-router";
import { KovilLogo, color } from "@kovil/ui";
import { isFirstRun } from "../src/i18n/localeStore";

// Splash ceiling from the design spec (c-splash): black screen with the logo, under 1 second.
const SPLASH_MS = 800;

export default function Index() {
  const router = useRouter();
  useEffect(() => {
    const id = setTimeout(() => router.replace(isFirstRun() ? "/language" : "/(shop)/(tabs)"), SPLASH_MS);
    return () => clearTimeout(id);
  }, [router]);
  return (
    <View style={{ flex: 1, backgroundColor: color.ink, alignItems: "center", justifyContent: "center" }}>
      <KovilLogo variant="inverse" width={180} />
    </View>
  );
}
