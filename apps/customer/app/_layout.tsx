import { Stack } from "expo-router";
import { StatusBar } from "expo-status-bar";
import { color } from "@kovil/ui";
import { CartProvider } from "../src/cart/CartProvider";
import { I18nProvider } from "../src/i18n";
import { SessionProvider } from "../src/session/SessionProvider";
import { usePushRegistration } from "../src/notifications/pushRegistration";
import { LaunchAdBridge } from "../src/launchAd/LaunchAdBridge";
import { NetworkBridge } from "../src/network/NetworkBridge";

function PushBridge() {
  usePushRegistration();
  return null;
}

export default function RootLayout() {
  return (
    <I18nProvider>
      <SessionProvider>
        <CartProvider>
          <PushBridge />
          <LaunchAdBridge />
          <NetworkBridge />
          <StatusBar style="light" />
          <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: color.ink }, animation: "fade" }}>
            <Stack.Screen name="(shop)" />
            <Stack.Screen name="(auth)" options={{ presentation: "modal", animation: "slide_from_bottom" }} />
            <Stack.Screen name="(seller)" />
          </Stack>
        </CartProvider>
      </SessionProvider>
    </I18nProvider>
  );
}
