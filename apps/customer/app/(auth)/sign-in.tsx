import { Link, useLocalSearchParams } from "expo-router";
import { Screen, Txt } from "@kovil/ui";
import { AuthForm } from "../../src/auth/AuthForm";
import { useT } from "../../src/i18n";
import { signUpHref } from "../../src/auth/loginGate";

export default function SignInScreen() {
  const { t } = useT();
  const { returnTo } = useLocalSearchParams<{ returnTo?: string }>();
  return (
    <Screen>
      <AuthForm intent="in" returnTo={returnTo} />
      <Link href={signUpHref(returnTo)} accessibilityRole="link">
        <Txt dim>{t("auth.noAccount")}</Txt>
      </Link>
    </Screen>
  );
}
