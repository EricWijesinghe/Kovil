import { Button, Screen, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { TermsChecklist } from "../../src/auth/TermsChecklist";
import { NO_TERMS, requiredAgreed, type TermsState } from "../../src/auth/termsAgreement";
import { useT } from "../../src/i18n";

/** Signup agreements (C-07): the shared agreement list, Continue needs the three required items. */
export default function TermsScreen() {
  const { t } = useT();
  const [agreed, setAgreed] = useState<TermsState>(NO_TERMS);
  return (
    <Screen>
      <Txt variant="headline" accessibilityRole="header">{t("signupFlow.terms.title")}</Txt>
      <TermsChecklist value={agreed} onChange={setAgreed} />
      <Txt variant="caption" dim>{t("signupFlow.terms.hint")}</Txt>
      <Button label={t("signupFlow.terms.next")} disabled={!requiredAgreed(agreed)}
        onPress={() => router.push("/(auth)/verify-email")} />
    </Screen>
  );
}
