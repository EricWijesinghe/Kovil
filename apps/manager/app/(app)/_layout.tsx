import { color } from "@kovil/ui";
import { Redirect, Stack } from "expo-router";
import { View } from "react-native";
import { useSession } from "../../src/auth/SessionProvider";
import { useT } from "../../src/i18n";
import { PushProvider } from "../../src/push/PushProvider";
import { AButton, AppBar } from "../../src/ui/Kit";
import { ErrorBox, Loading } from "../../src/ui/States";

/** Everything behind sign-in. Signed-out users land on /sign-in; a failed restore offers a retry. */
export default function AppLayout() {
  const { state, retry, signOut } = useSession();
  const { t } = useT();
  if (state.kind === "loading")
    return (
      <View style={{ flex: 1, backgroundColor: color.light.bg }}>
        <AppBar />
        <Loading />
      </View>
    );
  if (state.kind === "error") {
    return (
      <View style={{ flex: 1, backgroundColor: color.light.bg }}>
        <AppBar />
        <ErrorBox error={state.error} onRetry={retry} />
        <View style={{ padding: 16 }}>
          <AButton kind="o" label={t("auth.signOut")} onPress={() => void signOut()} />
        </View>
      </View>
    );
  }
  if (state.kind === "signedOut") return <Redirect href="/sign-in" />;
  return (
    <PushProvider>
      <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: color.light.bg } }} />
    </PushProvider>
  );
}
