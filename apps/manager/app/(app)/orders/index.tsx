import { useQuery } from "@tanstack/react-query";
import { router } from "expo-router";
import { useState } from "react";
import { ANOMALY_TYPES, type TrackingAnomalyType } from "../../../src/api/ops";
import { useT } from "../../../src/i18n";
import { qk } from "../../../src/queryKeys";
import { hoursSince, oldestFirst } from "../../../src/rules/time";
import { opsApi } from "../../../src/services";
import { SectionScreen } from "../../../src/ui/Gate";
import { Row, Tabs } from "../../../src/ui/Kit";
import { Empty, QueryView } from "../../../src/ui/States";

/** a-invoice: the four tracking anomaly lists (A-14). Search lives in the Search tab. */
export default function OrdersMonitor() {
  const { t } = useT();
  const [type, setType] = useState<TrackingAnomalyType>("MISSING_ENTRY");
  const counts = useQuery({ queryKey: qk.anomalyCounts, queryFn: opsApi.anomalyCounts });
  const q = useQuery({ queryKey: qk.anomalies(type), queryFn: () => opsApi.anomalies(type) });
  const tabs = ANOMALY_TYPES.map((k) => ({
    key: k,
    label: t(`order.anomaly.${k}`),
    count: counts.data?.[k],
  }));
  const now = Date.now();
  return (
    <SectionScreen
      section="orders"
      title={t("sec.orders")}
      padded={false}
      header={<Tabs tabs={tabs} value={type} onChange={setType} />}
      onRefresh={() => {
        void q.refetch();
        void counts.refetch();
      }}
      refreshing={q.isRefetching}
    >
      <QueryView q={q}>
        {(rows) =>
          rows.length === 0 ? (
            <Empty />
          ) : (
            <>
              {oldestFirst(rows, (r) => r.since ?? "").map((r) => (
                <Row
                  key={`${r.sellerOrderId}-${r.type}`}
                  title={r.orderNo}
                  sub={[
                    `${r.trackingNo ?? t("order.noTracking")}`,
                    r.since ? t("order.elapsed", { h: hoursSince(r.since, now) }) : null,
                  ]}
                  onPress={() => router.push(`/orders/number/${encodeURIComponent(r.orderNo)}` as never)}
                />
              ))}
            </>
          )
        }
      </QueryView>
    </SectionScreen>
  );
}
