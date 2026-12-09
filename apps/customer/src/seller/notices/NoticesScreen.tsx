import { Failed, Empty, GlassCard, Screen, Txt, space } from "@kovil/ui";
import { StyleSheet } from "react-native";
import { getFeeNotices, type FeeNotice } from "../../api/sellerNotices";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import { MoneyListSkeleton } from "../money/MoneySkeleton";
import { isoDate } from "../money/logic";
import { useAsyncData } from "../money/useAsyncData";
import { rateLabel } from "../money/settlementLogic";
import { daysUntil } from "./logic";

/** Seller notices (S-34): commission changes announced ahead of their effective date. */
export default function SellerNoticesScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { state, reload } = useAsyncData(getFeeNotices, token);
  return (
    <Screen>
      <Txt variant="title">{t("sellerNotices.title")}</Txt>
      {state.status === "loading" ? <MoneyListSkeleton /> : null}
      {state.status === "error" ? <Failed text={t("sellerNotices.loadFailed")} retryLabel={t("sellerNotices.retry")} onRetry={reload} /> : null}
      {state.status === "ready" && state.data.length === 0 ? <Empty text={t("sellerNotices.empty")} /> : null}
      {state.status === "ready" ? state.data.map((n) => <FeeNoticeCard key={n.id} notice={n} />) : null}
    </Screen>
  );
}

function FeeNoticeCard({ notice }: { notice: FeeNotice }) {
  const { t } = useT();
  const category = notice.categorySlug ?? t("sellerNotices.feeChange.allCategories");
  return (
    <GlassCard style={styles.card}>
      <Txt variant="bodyLg">{t("sellerNotices.feeChange.title")}</Txt>
      <Txt>{`${category} · ${t("sellerNotices.feeChange.rate", { rate: rateLabel(notice.rateBp) })}`}</Txt>
      <Txt variant="caption" dim>
        {t("sellerNotices.feeChange.effective", { date: isoDate(notice.effectiveFrom), days: daysUntil(notice.effectiveFrom, Date.now()) })}
      </Txt>
      <Txt variant="caption" dim>{t("sellerNotices.feeChange.rule")}</Txt>
    </GlassCard>
  );
}

const styles = StyleSheet.create({ card: { gap: space.xs } });
