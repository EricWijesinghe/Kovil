import { Button, Failed, Screen, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { getSellerBalance, listMyPayouts } from "../../../api/sellerMoney";
import { useT } from "../../../i18n";
import { BalanceCard } from "../../money/BalanceCard";
import { BalanceSkeleton, MoneyListSkeleton } from "../../money/MoneySkeleton";
import { PayoutList } from "../../money/PayoutList";
import { SellerFadeIn } from "../../money/SellerFadeIn";
import { useAsyncData } from "../../money/useAsyncData";
import { useSession } from "../../../session/SessionProvider";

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
      {state.status === "loading" ? (
        <>
          <BalanceSkeleton />
          <MoneyListSkeleton />
        </>
      ) : null}
      {state.status === "error" ? <Failed text={t("sellerMoney.loadFailed")} retryLabel={t("sellerMoney.retry")} onRetry={reload} /> : null}
      {state.status === "ready" ? (
        <SellerFadeIn>
          <BalanceCard balance={state.data.balance} />
          <PayoutList payouts={state.data.payouts} />
        </SellerFadeIn>
      ) : null}
      <Button label={t("sellerSettlement.open")} kind="glass" icon="receipt-outline" onPress={() => router.push("/(seller)/money/settlement")} />
      <Button label={t("sellerMoney.openAccount")} kind="glass" icon="card-outline" onPress={() => router.push("/(seller)/money/payout-account")} />
      <Button label={t("sellerMoney.openStatus")} kind="glass" icon="shield-checkmark-outline" onPress={() => router.push("/(seller)/money/status")} />
    </Screen>
  );
}
