import { Screen } from "@kovil/ui";
import { useLocalSearchParams } from "expo-router";
import { ResetPassword } from "../../src/auth/ResetPassword";

/** Deep link target from the reset mail: kovil://reset-password?token=... */
export default function ResetPasswordScreen() {
  const { token } = useLocalSearchParams<{ token?: string }>();
  return (
    <Screen>
      <ResetPassword token={typeof token === "string" ? token : ""} />
    </Screen>
  );
}
