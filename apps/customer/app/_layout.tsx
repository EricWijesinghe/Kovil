import { Stack } from "expo-router";
import { StatusBar } from "expo-status-bar";
import { lazy, Suspense } from "react";
import { color, stackAnimation } from "@kovil/ui";
import { useReducedMotion } from "react-native-reanimated";
import { CartProvider } from "../src/cart/CartProvider";
import { LoginSheetProvider } from "../src/auth/LoginSheet";
import { I18nProvider } from "../src/i18n";
import { SessionProvider } from "../src/session/SessionProvider";
import { usePushRegistration } from "../src/notifications/pushRegistration";
import { NetworkBridge } from "../src/network/NetworkBridge";

// Loaded after first paint: the welcome toast only appears once per sign-in with a guest cart (keeps the eager bundle in budget).
const MergeNotice = lazy(() => import("../src/cart/MergeNotice").then((m) => ({ default: m.MergeNotice })));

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
          <LoginSheetProvider>
            <PushBridge />
            <NetworkBridge />
            <StatusBar style="dark" />
            <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: color.light.bg }, animation: stackAnimation("push", reduced) }}>
              <Stack.Screen name="(shop)" />
              <Stack.Screen name="(auth)" options={{ presentation: "modal", animation: stackAnimation("modal", reduced) }} />
              <Stack.Screen name="(seller)" />
            </Stack>
            <Suspense fallback={null}>
              <MergeNotice />
            </Suspense>
          </LoginSheetProvider>
        </CartProvider>
      </SessionProvider>
    </I18nProvider>
  );
}
