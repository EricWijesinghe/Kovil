import { Link, useLocalSearchParams } from "expo-router";
import { Screen, Txt } from "@kovil/ui";
import { AuthForm } from "../../src/auth/AuthForm";
import { authHref } from "../../src/auth/signInHref";
import { useT } from "../../src/i18n";

export default function SignUpScreen() {
  const { t } = useT();
  const { returnTo } = useLocalSearchParams<{ returnTo?: string }>();
  return (
    <Screen>
      <AuthForm intent="up" returnTo={returnTo} />
      <Link href={authHref("sign-in", returnTo)} accessibilityRole="link">
        <Txt dim>{t("auth.haveAccount")}</Txt>
      </Link>
    </Screen>
  );
}
