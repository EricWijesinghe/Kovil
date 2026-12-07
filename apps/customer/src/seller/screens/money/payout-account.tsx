import { Failed, Loading, Screen, Txt } from "@kovil/ui";
import { getPayoutAccount } from "../../../api/sellerMoney";
import { useT } from "../../../i18n";
import { PayoutAccountForm } from "../../money/PayoutAccountForm";
import { useAsyncData } from "../../money/useAsyncData";
import { useSession } from "../../../session/SessionProvider";

/** Payout account screen: shows the masked account on file and a form to replace it. */
export default function PayoutAccountScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { state, reload } = useAsyncData(getPayoutAccount, token);
  return (
    <Screen>
      <Txt variant="title">{t("sellerMoney.account.title")}</Txt>
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? <Failed text={t("sellerMoney.loadFailed")} retryLabel={t("sellerMoney.retry")} onRetry={reload} /> : null}
      {state.status === "ready" ? <PayoutAccountForm current={state.data} onSaved={reload} /> : null}
    </Screen>
  );
}
