import { Failed, Loading, Screen, Txt } from "@kovil/ui";
import { getMySellerApplication, getMySellerProfile } from "../../../api/sellerMoney";
import { useT } from "../../../i18n";
import { ApplicationStatusCard } from "../../money/ApplicationStatusCard";
import { expectedMissing } from "../../money/expectedMissing";
import { useAsyncData } from "../../money/useAsyncData";
import { useSession } from "../../../session/SessionProvider";

const loadStatus = (token: string) =>
  Promise.all([getMySellerApplication(token).catch(expectedMissing), getMySellerProfile(token).catch(expectedMissing)])
    .then(([application, profile]) => ({ application, profile }));

/** Onboarding status: application state, KYC level and tier, masked registration numbers. */
export default function SellerStatusScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { state, reload } = useAsyncData(loadStatus, token);
  return (
    <Screen>
      <Txt variant="title">{t("sellerMoney.status.title")}</Txt>
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? <Failed text={t("sellerMoney.loadFailed")} retryLabel={t("sellerMoney.retry")} onRetry={reload} /> : null}
      {state.status === "ready" ? <ApplicationStatusCard application={state.data.application} profile={state.data.profile} /> : null}
    </Screen>
  );
}
