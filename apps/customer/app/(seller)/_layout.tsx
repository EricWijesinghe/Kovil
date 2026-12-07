import { color } from "@kovil/ui";
import { Redirect, Stack } from "expo-router";
import { useSession } from "../../src/session/SessionProvider";

/** Server role gate: customers are redirected and never see seller screens (ADR-012, FR-SEL). */
export default function SellerLayout() {
  const { hasRole } = useSession();
  if (!hasRole("SELLER")) return <Redirect href="/(shop)/(tabs)/profile" />;
  return <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: color.ink } }} />;
}
