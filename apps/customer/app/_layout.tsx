import { Platform } from "react-native";
import { useFonts } from "expo-font";
import { Stack } from "expo-router";
import { StatusBar } from "expo-status-bar";
import { color, stackAnimation } from "@kovil/ui";
import { useReducedMotion } from "react-native-reanimated";
import { CartProvider } from "../src/cart/CartProvider";
import { CartMergeNotice } from "../src/cart/CartMergeNotice";
import { LoginGateProvider } from "../src/auth/LoginGate";
import { I18nProvider } from "../src/i18n";
import { SessionProvider } from "../src/session/SessionProvider";
import { usePushRegistration } from "../src/notifications/pushRegistration";
import { NetworkBridge } from "../src/network/NetworkBridge";
import { KOVIL_FONT_ASSETS } from "../src/fonts";

function PushBridge() {
  usePushRegistration();
  return null;
}

export default function RootLayout() {
  const reduced = !!useReducedMotion();
  // Web registers its faces in +html.tsx; loading them here too would fetch every weight up front.
  const [fontsLoaded] = useFonts(Platform.OS === "web" ? {} : KOVIL_FONT_ASSETS);
  if (!fontsLoaded) return null;
  return (
    <I18nProvider>
      <SessionProvider>
        <CartProvider>
          <LoginGateProvider>
          <PushBridge />
          <NetworkBridge />
          <CartMergeNotice />
          <StatusBar style="dark" />
          <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: color.light.bg }, animation: stackAnimation("push", reduced) }}>
            <Stack.Screen name="(shop)" />
            <Stack.Screen name="(auth)" options={{ presentation: "modal", animation: stackAnimation("modal", reduced) }} />
            <Stack.Screen name="(seller)" />
          </Stack>
          </LoginGateProvider>
        </CartProvider>
      </SessionProvider>
    </I18nProvider>
  );
}
