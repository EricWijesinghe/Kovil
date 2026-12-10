import { Failed, Screen, Txt } from "@kovil/ui";
import { useCallback } from "react";
import { getFeeNotices, getSellerWarnings, type FeeNotice, type SellerWarnings } from "../../api/sellerMoney";
import { useT } from "../../i18n";
import { FeeNoticeList } from "../notices/FeeNoticeList";
import { WarningPanel } from "../notices/WarningPanel";
import { SellerFadeIn } from "../money/SellerFadeIn";
import { MoneyListSkeleton } from "../money/MoneySkeleton";
import { useAsyncData } from "../money/useAsyncData";
import { useSession } from "../../session/SessionProvider";

interface NoticeBoard {
  fees: FeeNotice[];
  warnings: SellerWarnings;
}

/** Seller notices (S-34, prototype s-notices): fee change notices with the old-rate rule, and warning history. */
export default function SellerNoticesScreen() {
  const { t } = useT();
  const { token } = useSession();
  const load = useCallback(
    (tk: string): Promise<NoticeBoard> =>
      Promise.all([getFeeNotices(tk), getSellerWarnings(tk)]).then(([fees, warnings]) => ({ fees, warnings })),
    [],
  );
  const { state, reload } = useAsyncData(load, token);
  return (
    <Screen>
      <Txt variant="title">{t("sellerNotices.title")}</Txt>
      {state.status === "loading" ? <MoneyListSkeleton /> : null}
      {state.status === "error" ? <Failed text={t("sellerNotices.loadFailed")} retryLabel={t("sellerNotices.retry")} onRetry={reload} /> : null}
      {state.status === "ready" ? (
        <SellerFadeIn>
          <Txt variant="bodyLg">{t("sellerNotices.fee.title")}</Txt>
          <FeeNoticeList notices={state.data.fees} />
          <WarningPanel warnings={state.data.warnings} />
        </SellerFadeIn>
      ) : null}
    </Screen>
  );
}
