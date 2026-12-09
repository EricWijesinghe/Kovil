import { Link, useLocalSearchParams } from "expo-router";
import { Screen, Txt } from "@kovil/ui";
import { AuthForm } from "../../src/auth/AuthForm";
import { useT } from "../../src/i18n";
import { signInHref } from "../../src/auth/loginGate";

export default function SignUpScreen() {
  const { t } = useT();
  const { returnTo } = useLocalSearchParams<{ returnTo?: string }>();
  return (
    <Screen>
      <AuthForm intent="up" returnTo={returnTo} />
      <Link href={signInHref(returnTo)} accessibilityRole="link">
        <Txt dim>{t("auth.haveAccount")}</Txt>
      </Link>
    </Screen>
  );
}
