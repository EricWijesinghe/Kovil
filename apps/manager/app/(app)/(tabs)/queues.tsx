import { space, Txt } from "@kovil/ui";
import { useQuery } from "@tanstack/react-query";
import { router } from "expo-router";
import type { DashboardKpis } from "../../../src/api/staff";
import { sectionAllowed, type SectionKey } from "../../../src/auth/policy";
import { useMe } from "../../../src/auth/SessionProvider";
import { useT, type MessageKey } from "../../../src/i18n";
import { qk } from "../../../src/queryKeys";
import { staffApi } from "../../../src/services";
import { Panel, Row } from "../../../src/ui/Kit";
import { Screen } from "../../../src/ui/Screen";
import { admin } from "../../../src/ui/palette";

interface Entry {
  section: SectionKey;
  route: string;
  label: MessageKey;
  count?: (k: DashboardKpis) => number;
}

/** Every work queue the role can open, with live counts from the dashboard (prototype sidebar badges). */
const ENTRIES: Entry[] = [
  {
    section: "chatEscalations",
    route: "/chats",
    label: "sec.chatEscalations",
    count: (k) => k.delayedReplyChats,
  },
  { section: "claims", route: "/claims", label: "sec.claims", count: (k) => k.helpRequests },
  { section: "reports", route: "/reports", label: "sec.reports", count: (k) => k.reportedPosts },
  {
    section: "sellerApplications",
    route: "/sellers",
    label: "sec.sellerApplications",
    count: (k) => k.sellerApplications,
  },
  { section: "review", route: "/products", label: "sec.review", count: (k) => k.productsTouchedToday },
  { section: "orders", route: "/orders", label: "sec.orders", count: (k) => k.trackingAnomalies },
  { section: "notices", route: "/notices", label: "sec.notices" },
  { section: "coupons", route: "/coupons", label: "sec.coupons" },
  { section: "points", route: "/points", label: "sec.points" },
];

export default function Queues() {
  const { t } = useT();
  const me = useMe();
  const q = useQuery({ queryKey: qk.dashboard, queryFn: staffApi.dashboard });
  return (
    <Screen
      title={t("tab.queues")}
      padded={false}
      onRefresh={() => void q.refetch()}
      refreshing={q.isRefetching}
    >
      {ENTRIES.filter((e) => sectionAllowed(me.role, e.section)).map((e) => {
        const n = e.count && q.data ? e.count(q.data.kpis) : undefined;
        return (
          <Row
            key={e.route}
            testID={`queue-${e.section}`}
            title={t(e.label)}
            onPress={() => router.push(e.route as never)}
            trailing={
              n ? (
                <Txt variant="bodyLg" tone={admin.pinkFigure} style={{ fontWeight: "800" }}>
                  {n}
                </Txt>
              ) : null
            }
          />
        );
      })}
      <Panel style={{ margin: space.lg }}>
        <Txt variant="caption" dim>
          {t("sec.webOnly")}
        </Txt>
      </Panel>
    </Screen>
  );
}
