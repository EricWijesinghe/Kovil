import { Empty, Failed, GlassCard, Screen, Txt } from "@kovil/ui";
import { useCallback } from "react";
import { getFeeNotices, getSellerWarnings, type FeeNotice, type SellerWarnings } from "../../api/sellerMoney";
import { useT } from "../../i18n";
import { FeeNoticeList } from "../notices/FeeNoticeList";
import { WarningPanel } from "../notices/WarningPanel";
import { SellerFadeIn } from "../money/SellerFadeIn";
import { MoneyListSkeleton } from "../money/MoneySkeleton";
import { useAsyncData } from "../money/useAsyncData";
import { isoDate } from "../penalties/logic";
import { getPenaltyStatus, listSellerNotices, type NoticeView, type PenaltyStatus } from "../penalties/penaltiesApi";
import { WarningAlert } from "../penalties/WarningAlert";
import { useSession } from "../../session/SessionProvider";

interface NoticeBoard {
  fees: FeeNotice[];
  warnings: SellerWarnings;
  notices: NoticeView[];
  penalties: PenaltyStatus;
}

/**
 * Seller notices (S-31, S-34, prototype s-notices): the exposure-block alert, fee change notices with
 * the old-rate rule, commission change notices (30 days ahead), and the warning history.
 */
export default function SellerNoticesScreen() {
  const { t } = useT();
  const { token } = useSession();
  const load = useCallback(
    (tk: string): Promise<NoticeBoard> =>
      Promise.all([getFeeNotices(tk), getSellerWarnings(tk), listSellerNotices(tk), getPenaltyStatus(tk)]).then(
        ([fees, warnings, notices, penalties]) => ({ fees, warnings, notices, penalties }),
      ),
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
          <WarningAlert status={state.data.penalties} />
          <Txt variant="bodyLg">{t("sellerNotices.fee.title")}</Txt>
          <FeeNoticeList notices={state.data.fees} />
          <GlassCard>
            <Txt variant="bodyLg">{t("sellerNotices.notices")}</Txt>
            {state.data.notices.length === 0 ? <Empty text={t("sellerNotices.noNotices")} /> : null}
            {state.data.notices.map((n) => (
              <Txt key={n.id} variant="body">
                {t("sellerNotices.commission", { rate: n.ratePercent, date: isoDate(n.effectiveAt) })}
              </Txt>
            ))}
          </GlassCard>
          <WarningPanel warnings={state.data.warnings} />
        </SellerFadeIn>
      ) : null}
    </Screen>
  );
}
