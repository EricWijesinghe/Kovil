import { Failed, Loading, Screen, Txt } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { getPayoutAccount } from "../../../api/sellerMoney";
import { useT } from "../../../i18n";
import { PayoutAccountForm } from "../../money/PayoutAccountForm";
import { useAsyncData } from "../../money/useAsyncData";
import { useSession } from "../../../session/SessionProvider";

/**
 * Payout account screen: shows the masked account on file and a form to replace it.
 * Also the onboarding bank step (returnStep = wizard step to resume after saving). Sole importer of PayoutAccountForm.
 */
export default function PayoutAccountScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { returnStep } = useLocalSearchParams<{ returnStep?: string }>();
  const { state, reload } = useAsyncData(getPayoutAccount, token);
  const onSaved = () => (returnStep ? router.replace({ pathname: "/(seller)/onboarding/status", params: { step: returnStep } }) : reload());
  return (
    <Screen>
      <Txt variant="title">{t("sellerMoney.account.title")}</Txt>
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? <Failed text={t("sellerMoney.loadFailed")} retryLabel={t("sellerMoney.retry")} onRetry={reload} /> : null}
      {state.status === "ready" ? <PayoutAccountForm current={state.data} onSaved={onSaved} /> : null}
    </Screen>
  );
}
