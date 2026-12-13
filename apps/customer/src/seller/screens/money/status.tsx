import { Failed, Loading, Screen, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { ApiError } from "../../../api/client";
import { getMySellerApplication, getMySellerProfile } from "../../../api/sellerMoney";
import { useT } from "../../../i18n";
import { ApplicationStatusCard } from "../../money/ApplicationStatusCard";
import { useAsyncData } from "../../money/useAsyncData";
import { useSession } from "../../../session/SessionProvider";

/** 404 (no application yet) and 403 (SELLER grant not issued) are expected states, so they resolve to null. */
const expectedMissing = (e: unknown): null => {
  if (e instanceof ApiError && (e.status === 403 || e.status === 404)) return null;
  throw e;
};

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
      {state.status === "ready" ? (
        <ApplicationStatusCard
          application={state.data.application}
          profile={state.data.profile}
          onDocumentsChanged={reload}
          onReapply={() => router.push("/(seller)/onboarding/status")}
        />
      ) : null}
    </Screen>
  );
}
