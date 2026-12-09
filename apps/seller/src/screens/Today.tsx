import { useInfiniteQuery } from "@tanstack/react-query";
import { listSellerOrders, type SellerOrder } from "../api";
import { useAuth } from "../auth";
import { useT } from "../i18n";
import { Button } from "../ui/Button";
import { PageFrame } from "../ui/PageFrame";
import { statusKey, summarizeToday } from "../todayRules";

const won = (krw: number): string => `${krw.toLocaleString("ko-KR")}`;

export function TodayScreen() {
  const { t } = useT();
  const { session } = useAuth();
  const orders = useInfiniteQuery({
    queryKey: ["seller", "orders", session?.me.id],
    queryFn: ({ pageParam }) => listSellerOrders(session!, pageParam),
    initialPageParam: undefined as string | undefined,
    getNextPageParam: (last) => last.nextCursor ?? undefined,
    enabled: session !== null,
  });

  const rows: readonly SellerOrder[] = orders.data?.pages.flatMap((p) => p.items) ?? [];
  const summary = summarizeToday(rows);

  return (
    <PageFrame title={t("today.title")}>
      <p className="mb-3.5 block text-[13px] text-dim">{t("today.subtitle", { count: rows.length })}</p>

      <div className="mb-[18px] grid grid-cols-[repeat(auto-fit,minmax(130px,1fr))] gap-2.5">
        <Kpi label={t("today.kpi.newOrders")} value={summary.newOrders} tone="pink" />
        <Kpi label={t("today.kpi.shipDue")} value={summary.shipDue} />
      </div>

      <div className="rounded-xl border border-rule bg-canvas p-4">
        <div className="mb-3 flex items-center justify-between">
          <h2 className="text-[15px] font-bold">{t("today.ordersTitle")}</h2>
        </div>
        {orders.isError && (
          <div role="alert" className="flex items-center gap-3 text-sm text-red-600">
            {t("today.loadError")}
            <Button variant="outline" size="sm" onClick={() => void orders.refetch()}>
              {t("today.retry")}
            </Button>
          </div>
        )}
        {!orders.isError && rows.length === 0 && !orders.isPending && <p className="text-sm text-dim">{t("today.empty")}</p>}
        {rows.length > 0 && (
          <table className="w-full border-collapse text-left">
            <thead>
              <tr>
                <th className="font-semibold">{t("today.colOrderNo")}</th>
                <th className="font-semibold">{t("today.colItems")}</th>
                <th className="font-semibold">{t("today.colStatus")}</th>
                <th className="text-right font-semibold">{t("today.colTotal")}</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((o) => (
                <tr key={o.id}>
                  <td className="whitespace-nowrap tabular-nums">{o.id.slice(0, 8)}</td>
                  <td>{o.items.map((i) => `${i.productTitle} × ${i.qty}`).join(", ")}</td>
                  <td className="whitespace-nowrap">{t(`status.${statusKey(o.status)}`)}</td>
                  <td className="text-right whitespace-nowrap tabular-nums">{won(o.subtotalKrw)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
        {orders.hasNextPage && (
          <div className="mt-3">
            <Button variant="outline" size="sm" onClick={() => void orders.fetchNextPage()} disabled={orders.isFetchingNextPage}>
              {t("today.more")}
            </Button>
          </div>
        )}
      </div>
    </PageFrame>
  );
}

/** Prototype `.kc`: white card, 13px label, 28px number. Pink only for numbers that need action. */
function Kpi({ label, value, tone }: { readonly label: string; readonly value: number; readonly tone?: "pink" }) {
  return (
    <div className="rounded-xl border border-rule bg-canvas px-4 py-3.5">
      <div className="text-[13px] text-[#666666]">{label}</div>
      <div className={`mt-1 text-[28px] leading-[1.2] font-bold tabular-nums ${tone === "pink" ? "text-[#E5226F]" : ""}`}>{value}</div>
    </div>
  );
}
