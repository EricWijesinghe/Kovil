import { useInfiniteQuery } from "@tanstack/react-query";
import { listSellerOrders, type SellerOrder } from "../api";
import { useAuth } from "../auth";
import { useT } from "../i18n";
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
    <section className="flex flex-col gap-6">
      <header>
        <h1 className="text-2xl font-bold">{t("today.title")}</h1>
        <p className="text-sm text-neutral-500">{t("today.subtitle", { count: rows.length })}</p>
      </header>

      <div className="grid grid-cols-2 gap-4">
        <Kpi label={t("today.kpi.newOrders")} value={summary.newOrders} highlight />
        <Kpi label={t("today.kpi.shipDue")} value={summary.shipDue} />
      </div>

      <div className="flex flex-col gap-3">
        <h2 className="text-lg font-bold">{t("today.ordersTitle")}</h2>
        {orders.isError && (
          <div role="alert" className="flex items-center gap-3 text-sm text-red-600">
            {t("today.loadError")}
            <button type="button" className="underline" onClick={() => void orders.refetch()}>
              {t("today.retry")}
            </button>
          </div>
        )}
        {!orders.isError && rows.length === 0 && !orders.isPending && <p className="text-sm text-neutral-500">{t("today.empty")}</p>}
        {rows.length > 0 && (
          <table className="w-full border-collapse text-left text-sm">
            <thead>
              <tr className="border-b border-neutral-200 text-neutral-500">
                <th className="py-2 font-medium">{t("today.colOrderNo")}</th>
                <th className="font-medium">{t("today.colItems")}</th>
                <th className="font-medium">{t("today.colStatus")}</th>
                <th className="text-right font-medium">{t("today.colTotal")}</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((o) => (
                <tr key={o.id} className="border-b border-neutral-100">
                  <td className="py-3 font-mono text-xs">{o.id.slice(0, 8)}</td>
                  <td>{o.items.map((i) => `${i.productTitle} × ${i.qty}`).join(", ")}</td>
                  <td>{t(`status.${statusKey(o.status)}`)}</td>
                  <td className="text-right">{won(o.subtotalKrw)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
        {orders.hasNextPage && (
          <button type="button" className="self-start text-sm underline" onClick={() => void orders.fetchNextPage()} disabled={orders.isFetchingNextPage}>
            {t("today.more")}
          </button>
        )}
      </div>
    </section>
  );
}

function Kpi({ label, value, highlight = false }: { readonly label: string; readonly value: number; readonly highlight?: boolean }) {
  return (
    <div className="rounded-xl border border-neutral-200 p-5">
      <div className="text-sm text-neutral-500">{label}</div>
      <div className={`mt-1 text-3xl font-bold ${highlight ? "text-[#E5226F]" : ""}`}>{value}</div>
    </div>
  );
}
