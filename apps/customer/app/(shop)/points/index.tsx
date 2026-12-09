import { Badge, Button, Chip, Empty, Failed, GlassCard, Screen, Txt, ListSkeleton } from "@kovil/ui";
import { useEffect, useState } from "react";
import {
  checkInForPoints, getPointsBalance, listPointsHistory,
  type PointsBalance, type PointsHistoryItem,
} from "../../../src/api/points";
import { MIN_USE_POINTS } from "../../../src/checkout/pointsMath";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { EARN_RATES, expiringSoonNotice, filterHistory, type PointsFilter } from "../../../src/points/pointsModel";

type State =
  | { status: "loading" }
  | { status: "error" }
  | { status: "ready"; balance: PointsBalance; history: PointsHistoryItem[] };

const FILTERS: PointsFilter[] = ["ALL", "EARNED", "USED", "EXPIRED"];

/** Points balance, tier, earn table, check-in reward, filterable ledger movements. */
export default function PointsScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });
  const [busy, setBusy] = useState(false);
  const [filter, setFilter] = useState<PointsFilter>("ALL");

  const load = () => {
    if (!token) return;
    setState({ status: "loading" });
    Promise.all([getPointsBalance(token), listPointsHistory(token)])
      .then(([balance, history]) => setState({ status: "ready", balance, history }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token]);

  const checkIn = () => {
    if (!token || busy) return;
    setBusy(true);
    checkInForPoints(token)
      .then(load)
      .catch(load) // 409 means today's reward is already claimed; reload shows the true state
      .finally(() => setBusy(false));
  };

  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("points.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  const { balance: b, history } = state;
  const rows = filterHistory(history, filter);
  const expiring = expiringSoonNotice(b);
  const earnRows = [
    { key: "review", label: t("points.earnTable.review"), points: EARN_RATES.review },
    { key: "photoReview", label: t("points.earnTable.photoReview"), points: EARN_RATES.photoReview },
    { key: "ootd", label: t("points.earnTable.ootd"), points: EARN_RATES.ootd },
    { key: "comment", label: t("points.earnTable.comment"), points: EARN_RATES.comment },
  ];
  return (
    <Screen>
      <Txt variant="title">{t("points.title")}</Txt>
      <GlassCard strong>
        <Txt variant="caption" dim>{t("points.balanceLabel")}</Txt>
        <Txt variant="title">{t("points.amount", { points: b.balance.toLocaleString() })}</Txt>
        {expiring ? (
          <Txt variant="caption" dim>
            {t("points.expiringSoon", { points: expiring.points.toLocaleString(), date: expiring.expiresAt.toLocaleDateString() })}
          </Txt>
        ) : null}
        <Badge label={t(`points.tier.${b.tier}`)} />
        <Txt variant="caption" dim>{t("points.earnRate", { percent: (b.earnRateBp / 100).toFixed(1) })}</Txt>
        <Txt variant="caption" dim>{t("points.valueNote")}</Txt>
        <Txt variant="caption" dim>{t("points.minUseNote", { points: MIN_USE_POINTS.toLocaleString() })}</Txt>
        <Txt variant="caption" dim>{t("points.spendCap", { percent: (b.maxSpendBp / 100).toFixed(0) })}</Txt>
      </GlassCard>
      <Button
        label={b.checkedInToday ? t("points.checkedIn") : t("points.checkIn")}
        onPress={b.checkedInToday ? undefined : checkIn}
        busy={busy}
        disabled={b.checkedInToday}
      />
      <Txt variant="caption" dim>{t("points.earnTable.title")}</Txt>
      <GlassCard>
        {earnRows.map((row) => (
          <Txt key={row.key}>{row.label} · {t("points.earnTable.amount", { points: row.points.toLocaleString() })}</Txt>
        ))}
      </GlassCard>
      <Txt variant="caption" dim>{t("points.historyTitle")}</Txt>
      {FILTERS.map((f) => (
        <Chip key={f} label={t(`points.filter.${f.toLowerCase()}`)} selected={filter === f} onPress={() => setFilter(f)} />
      ))}
      {rows.length === 0 ? <Empty text={t("points.empty")} /> : null}
      {rows.map((item) => (
        <GlassCard key={item.id}>
          <Txt>{t(`points.kind.${item.kind}`)}</Txt>
          <Txt variant="caption" dim>{item.createdAt.slice(0, 10)} · {item.points > 0 ? "+" : ""}{item.points.toLocaleString()}</Txt>
        </GlassCard>
      ))}
    </Screen>
  );
}
