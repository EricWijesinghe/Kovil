import { api } from "../api/instance";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { Badge, PageTitle, Panel } from "../ui/primitives";
import { t } from "../i18n/useT";
import { formatKrw } from "../i18n/format";

/** Read-only order list (STAFF+). Buyer shown as id; status and totals from the admin orders API (P3). */
export function OrdersScreen() {
  return (
    <Gate min="STAFF">{() => (
      <>
        <PageTitle>{t("o.orders")}</PageTitle>
        <CursorList
          queryKey={["orders"]}
          fetchPage={(cursor) => api.orders(cursor)}
          emptyLabel={t("o.queueEmpty")}
          renderItem={(o) => (
            <Panel className="flex flex-wrap items-center justify-between gap-2">
              <span>
                <span className="font-medium tabular-nums">{o.orderNo}</span>{" "}
                <span className="text-sm text-white/[0.74]">{t("cn.orderPlaced")} {o.createdAt.slice(0, 10)}</span>
                <span className="block text-sm text-white/[0.74]">{t("order.sellerCount", { count: o.sellerCount })} · {o.buyerId.slice(0, 8)}</span>
              </span>
              <span className="flex items-center gap-3">
                <span className="tabular-nums text-saffron">{formatKrw(o.totalKrw)}</span>
                <Badge label={t(`order.status.${o.status}`)} />
              </span>
            </Panel>
          )}
        />
      </>
    )}</Gate>
  );
}
