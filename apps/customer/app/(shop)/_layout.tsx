import { color, stackAnimation } from "@kovil/ui";
import { Stack } from "expo-router";
import { useReducedMotion } from "react-native-reanimated";

export default function ShopLayout() {
  const reduced = !!useReducedMotion();
  return (
    <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: color.light.bg } }}>
      <Stack.Screen name="(tabs)" options={{ animation: "fade" }} />
      <Stack.Screen name="product/[id]" options={{ animation: stackAnimation("push", reduced) }} />
      <Stack.Screen name="search" options={{ animation: stackAnimation("modal", reduced) }} />
      <Stack.Screen name="community/post/[id]" options={{ animation: stackAnimation("push", reduced) }} />
      <Stack.Screen name="community/write" options={{ animation: stackAnimation("modal", reduced) }} />
      <Stack.Screen name="community/write-question" options={{ animation: stackAnimation("modal", reduced) }} />
    </Stack>
  );
}
