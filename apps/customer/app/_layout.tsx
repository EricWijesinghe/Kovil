import { Stack } from "expo-router";
import { StatusBar } from "expo-status-bar";
import { color, stackAnimation } from "@kovil/ui";
import { useReducedMotion } from "react-native-reanimated";
import { CartProvider } from "../src/cart/CartProvider";
import { CartMergeNotice } from "../src/cart/CartMergeNotice";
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
  const reduced = !!useReducedMotion();
  return (
    <I18nProvider>
      <SessionProvider>
        <CartProvider>
          <PushBridge />
          <LaunchAdBridge />
          <NetworkBridge />
          <CartMergeNotice />
          <StatusBar style="dark" />
          <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: color.light.bg }, animation: stackAnimation("push", reduced) }}>
            <Stack.Screen name="(shop)" />
            <Stack.Screen name="(auth)" options={{ presentation: "modal", animation: stackAnimation("modal", reduced) }} />
            <Stack.Screen name="(seller)" />
          </Stack>
        </CartProvider>
      </SessionProvider>
    </I18nProvider>
  );
}
