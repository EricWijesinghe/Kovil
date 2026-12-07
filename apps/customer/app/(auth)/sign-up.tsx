import { Link } from "expo-router";
import { Screen, Txt } from "@kovil/ui";
import { AuthForm } from "../../src/auth/AuthForm";
import { useT } from "../../src/i18n";

export default function SignUpScreen() {
  const { t } = useT();
  return (
    <Screen>
      <AuthForm intent="up" />
      <Link href="/(auth)/sign-in" accessibilityRole="link">
        <Txt dim>{t("auth.haveAccount")}</Txt>
      </Link>
    </Screen>
  );
}
