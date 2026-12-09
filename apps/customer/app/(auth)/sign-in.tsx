import { Link, useLocalSearchParams } from "expo-router";
import { Screen, Txt } from "@kovil/ui";
import { AuthForm } from "../../src/auth/AuthForm";
import { useT } from "../../src/i18n";

export default function SignInScreen() {
  const { t } = useT();
  const { returnTo } = useLocalSearchParams<{ returnTo?: string }>();
  return (
    <Screen>
      {returnTo ? <Txt variant="bodyLg">{t("auth.gate.offer")}</Txt> : null}
      <AuthForm intent="in" returnTo={returnTo} />
      <Link href="/(auth)/sign-up" accessibilityRole="link">
        <Txt dim>{t("auth.noAccount")}</Txt>
      </Link>
    </Screen>
  );
}
