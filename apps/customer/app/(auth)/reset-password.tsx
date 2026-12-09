import { Screen } from "@kovil/ui";
import { useLocalSearchParams } from "expo-router";
import { ResetPassword } from "../../src/auth/ResetPassword";

/** Opened from the reset email. The token is the only credential; there is no session. */
export default function ResetPasswordScreen() {
  const { token } = useLocalSearchParams<{ token?: string }>();
  return (
    <Screen>
      <ResetPassword token={token} />
    </Screen>
  );
}
