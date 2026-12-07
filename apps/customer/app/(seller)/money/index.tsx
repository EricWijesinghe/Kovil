import { Button, Failed, Loading, Screen, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { getSellerBalance, listMyPayouts } from "../../../src/api/sellerMoney";
import { useT } from "../../../src/i18n";
import { BalanceCard } from "../../../src/seller/money/BalanceCard";
import { PayoutList } from "../../../src/seller/money/PayoutList";
import { useAsyncData } from "../../../src/seller/money/useAsyncData";
import { useSession } from "../../../src/session/SessionProvider";

const loadMoney = (token: string) =>
  Promise.all([getSellerBalance(token), listMyPayouts(token)]).then(([balance, payouts]) => ({ balance, payouts }));

/** Settlement home: balance card, payout history, and links to the account form and onboarding status. */
export default function SellerMoneyScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { state, reload } = useAsyncData(loadMoney, token);
  return (
    <Screen>
      <Txt variant="title">{t("sellerMoney.title")}</Txt>
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? <Failed text={t("sellerMoney.loadFailed")} retryLabel={t("sellerMoney.retry")} onRetry={reload} /> : null}
      {state.status === "ready" ? (
        <>
          <BalanceCard balance={state.data.balance} />
          <PayoutList payouts={state.data.payouts} />
        </>
      ) : null}
      <Button label={t("sellerMoney.openAccount")} kind="glass" icon="card-outline" onPress={() => router.push("/(seller)/money/payout-account")} />
      <Button label={t("sellerMoney.openStatus")} kind="glass" icon="shield-checkmark-outline" onPress={() => router.push("/(seller)/money/status")} />
    </Screen>
  );
}
