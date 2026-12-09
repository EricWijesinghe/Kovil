import { Button, Screen, Txt } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useState } from "react";
import { TermsChecklist } from "../../src/auth/TermsChecklist";
import { NO_TERMS, requiredAgreed, type TermsState } from "../../src/auth/termsAgreement";
import { safeReturnTo } from "../../src/auth/validate";
import { useT } from "../../src/i18n";

/** Signup agreements (C-07): the shared agreement list, Continue needs the three required items. */
export default function TermsScreen() {
  const { t } = useT();
  const { returnTo } = useLocalSearchParams<{ returnTo?: string }>();
  const [agreed, setAgreed] = useState<TermsState>(NO_TERMS);
  return (
    <Screen>
      <Txt variant="headline" accessibilityRole="header">{t("signupFlow.terms.title")}</Txt>
      <TermsChecklist value={agreed} onChange={setAgreed} />
      <Txt variant="caption" dim>{t("signupFlow.terms.hint")}</Txt>
      <Button label={t("signupFlow.terms.next")} disabled={!requiredAgreed(agreed)}
        onPress={() => router.replace(returnTo ? (safeReturnTo(returnTo) as never) : ("/(shop)/style-quiz/style" as never))} />
    </Screen>
  );
}
