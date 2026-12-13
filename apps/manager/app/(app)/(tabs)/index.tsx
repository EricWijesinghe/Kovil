import { space, Txt } from "@kovil/ui";
import { useQuery } from "@tanstack/react-query";
import { router } from "expo-router";
import { useEffect } from "react";
import { View } from "react-native";
import type { AdminDashboard } from "../../../src/api/staff";
import { useMe } from "../../../src/auth/SessionProvider";
import { useT, type MessageKey } from "../../../src/i18n";
import { groupDigits } from "../../../src/i18n/translate";
import { setUrgentBadge } from "../../../src/push/registration";
import { queueCards, urgentTotal, type QueueCard } from "../../../src/queues/urgent";
import { kstStamp } from "../../../src/rules/time";
import { qk } from "../../../src/queryKeys";
import { staffApi } from "../../../src/services";
import { KpiCard, Spark } from "../../../src/ui/KpiCard";
import { Panel } from "../../../src/ui/Kit";
import { Screen } from "../../../src/ui/Screen";
import { QueryView } from "../../../src/ui/States";

/** a-dash: exceptions only, as number cards; each opens its list. Below, 14-day sales and sign-ups. */
export default function Dashboard() {
  const { t } = useT();
  const me = useMe();
  const q = useQuery({ queryKey: qk.dashboard, queryFn: staffApi.dashboard, refetchInterval: 60_000 });
  const cards = q.data ? queueCards(q.data.kpis, me.role) : [];
  const urgent = urgentTotal(cards);
  useEffect(() => {
    if (q.data) void setUrgentBadge(urgent);
  }, [q.data, urgent]);

  return (
    <Screen title={t("dash.title")} onRefresh={() => void q.refetch()} refreshing={q.isRefetching}>
      <QueryView q={q}>
        {(d) => (
          <>
            <Txt variant="caption" dim>
              {t("dash.asOf", { time: kstStamp(new Date(q.dataUpdatedAt).toISOString()) })}
            </Txt>
            <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
              {cards.map((c) => (
                <KpiCard
                  key={c.key}
                  testID={`kpi-${c.key}`}
                  label={t(LABEL[c.key])}
                  value={c.count}
                  sub={subLine(c, d, t)}
                  tone={c.tone}
                  onPress={() => router.push(c.route as never)}
                />
              ))}
            </View>
            {d.commerce ? <Commerce c={d.commerce} /> : null}
          </>
        )}
      </QueryView>
    </Screen>
  );
}

const LABEL: Record<QueueCard["key"], MessageKey> = {
  productsToday: "dash.productsToday",
  delayedChats: "dash.delayedChats",
  helpClaims: "dash.helpClaims",
  tracking: "dash.tracking",
  reportedPosts: "dash.reportedPosts",
  sellerApplications: "dash.sellerApplications",
};

function subLine(c: QueueCard, d: AdminDashboard, t: ReturnType<typeof useT>["t"]): string | undefined {
  const k = d.kpis;
  switch (c.key) {
    case "productsToday":
      return t("dash.productsTodaySub", { pct: k.productsReviewedPct });
    case "delayedChats":
      return t("dash.delayedChatsSub");
    case "helpClaims":
      return t("dash.helpClaimsSub");
    case "tracking":
      return t("dash.trackingSub", {
        a: k.trackingMissingEntry,
        b: k.trackingNotCollected,
        c: k.trackingOther,
      });
    case "reportedPosts":
      return t("dash.reportedPostsSub", { n: k.autoHiddenPosts });
    case "sellerApplications":
      return undefined;
  }
}

function Commerce({ c }: { c: NonNullable<AdminDashboard["commerce"]> }) {
  const { t } = useT();
  const sales = c.sales.reduce((n, s) => n + s.totalKrw, 0);
  const signups = c.signups.reduce((n, s) => n + s.newCustomers, 0);
  return (
    <>
      <Panel>
        <Txt variant="title">{t("dash.sales")}</Txt>
        <Txt style={{ fontSize: 26, fontWeight: "800" }}>{t("c.krw", { amount: groupDigits(sales) })}</Txt>
        <Txt variant="caption" dim>
          {t("dash.salesSub", { o: c.overseasCardPct, d: c.domesticCardPct, t: c.transferPct })}
        </Txt>
        <Spark values={c.sales.map((s) => s.totalKrw)} />
      </Panel>
      <Panel>
        <Txt variant="title">{t("dash.signups")}</Txt>
        <Txt style={{ fontSize: 26, fontWeight: "800" }}>{t("dash.people", { n: groupDigits(signups) })}</Txt>
        <Txt variant="caption" dim>
          {t("dash.signupsSub", { s: c.surveyCompletePct, f: c.firstPurchasePct })}
        </Txt>
        <Spark values={c.signups.map((s) => s.newCustomers)} />
      </Panel>
    </>
  );
}
