import { color } from "@kovil/ui";
import { Stack } from "expo-router";

export default function ShopLayout() {
  return (
    <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: color.ink } }}>
      <Stack.Screen name="(tabs)" />
      <Stack.Screen name="product/[id]" options={{ animation: "slide_from_right" }} />
      <Stack.Screen name="search" options={{ animation: "slide_from_bottom" }} />
    </Stack>
  );
}
