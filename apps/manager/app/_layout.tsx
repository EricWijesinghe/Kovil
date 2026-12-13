import { color } from "@kovil/ui";
import { AppConfigProvider } from "@kovil/config/app-config";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { useFonts } from "expo-font";
import { Stack } from "expo-router";
import { StatusBar } from "expo-status-bar";
import { SafeAreaProvider } from "react-native-safe-area-context";
import { SessionProvider } from "../src/auth/SessionProvider";
import { StepUpHost } from "../src/auth/StepUpHost";
import { appConfig } from "../src/config/appConfig";
import { MANAGER_FONT_ASSETS } from "../src/fonts";
import { I18nProvider } from "../src/i18n";
import { TurnstileHost } from "../src/turnstile/TurnstileHost";

const queryClient = new QueryClient({ defaultOptions: { queries: { staleTime: 15_000, retry: 1 } } });

export default function RootLayout() {
  const [fontsLoaded] = useFonts(MANAGER_FONT_ASSETS);
  if (!fontsLoaded) return null;
  return (
    <AppConfigProvider client={appConfig}>
      <SafeAreaProvider>
        <QueryClientProvider client={queryClient}>
          <I18nProvider>
            <SessionProvider>
              <StatusBar style="light" />
              <Stack
                screenOptions={{ headerShown: false, contentStyle: { backgroundColor: color.light.bg } }}
              />
              <TurnstileHost />
              <StepUpHost />
            </SessionProvider>
          </I18nProvider>
        </QueryClientProvider>
      </SafeAreaProvider>
    </AppConfigProvider>
  );
}
