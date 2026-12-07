import { Link } from "expo-router";
import { Screen, Txt } from "@kovil/ui";
import { AuthForm } from "../../src/auth/AuthForm";
import { useT } from "../../src/i18n";

export default function SignInScreen() {
  const { t } = useT();
  return (
    <Screen>
      <AuthForm intent="in" />
      <Link href="/(auth)/sign-up" accessibilityRole="link">
        <Txt dim>{t("auth.noAccount")}</Txt>
      </Link>
    </Screen>
  );
}
