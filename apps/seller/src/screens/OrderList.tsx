import { useState } from "react";
import { markSellerOrderPreparing, markSellerOrderSoldOut } from "../api";
import { useAuth } from "../auth";
import { useT } from "../i18n";
import { runPerOrder, type RowResult } from "../orderActions";
import { canConfirm, canSoldOut, shortId, statusForTab, toggleSelection } from "../orderRules";
import { Button } from "../ui/Button";
import { BatchReport } from "../ui/BatchReport";
import { OrderTable } from "../ui/OrderTable";
import { OrderTabs } from "../ui/OrderTabs";
import { PageFrame } from "../ui/PageFrame";
import { Panel } from "../ui/Panel";
import { useRefreshSellerData, useSellerOrders } from "../useSellerOrders";

/** s-orders: one status tab of the seller order list. Bulk 주문 확인 and 품절 취소 act on checked rows. */
export function OrderListScreen({ tab }: { readonly tab: string }) {
  const { t } = useT();
  const { session } = useAuth();
  const status = statusForTab(tab);
  const orders = useSellerOrders(status);
  const refresh = useRefreshSellerData();
  const [selected, setSelected] = useState<ReadonlySet<string>>(new Set());
  const [soldOutOpen, setSoldOutOpen] = useState(false);
  const [report, setReport] = useState<readonly RowResult[] | null>(null);
  const [busy, setBusy] = useState(false);

  const picked = orders.rows.filter((o) => selected.has(o.id));
  const confirmIds = picked.filter(canConfirm).map((o) => o.id);
  const soldOutIds = picked.filter(canSoldOut).map((o) => o.id);

  const runBulk = async (ids: readonly string[], action: (id: string) => Promise<unknown>) => {
    setBusy(true);
    const results = await runPerOrder(ids, action);
    setReport(results);
    setSelected(new Set());
    setSoldOutOpen(false);
    setBusy(false);
    await refresh();
  };

  const onConfirm = () => session && void runBulk(confirmIds, (id) => markSellerOrderPreparing(session, id));
  const onSoldOut = () => session && void runBulk(soldOutIds, (id) => markSellerOrderSoldOut(session, id));

  return (
    <PageFrame title={t("nav.orders")}>
      <OrderTabs active={tab} />
      <div className="mb-3.5 flex flex-wrap items-center justify-end gap-2">
        <Button variant="outline" size="sm" disabled={soldOutIds.length === 0 || busy} onClick={() => setSoldOutOpen(true)}>
          {t("orders.soldOut")}
        </Button>
        {status === "PAID" && (
          <Button size="sm" disabled={confirmIds.length === 0 || busy} onClick={onConfirm}>
            {t("orders.confirm", { count: confirmIds.length })}
          </Button>
        )}
      </div>

      <BatchReport results={report} />

      {soldOutOpen && (
        <Panel title={t("orders.soldOutTitle")} className="border-[#111111]">
          <p className="mb-2 text-sm">{t("orders.soldOutBody", { count: soldOutIds.length })}</p>
          <p className="mb-3 text-xs text-dim">{soldOutIds.map((id) => shortId(id)).join(", ")}</p>
          <div className="flex justify-end gap-2">
            <Button variant="outline" size="sm" onClick={() => setSoldOutOpen(false)}>
              {t("orders.close")}
            </Button>
            <Button size="sm" disabled={busy} onClick={onSoldOut}>
              {t("orders.soldOutConfirm")}
            </Button>
          </div>
        </Panel>
      )}

      {orders.isError && (
        <div role="alert" className="mb-3 flex items-center gap-3 text-sm text-red-600">
          {t("orders.loadError")}
          <Button variant="outline" size="sm" onClick={() => void orders.refetch()}>
            {t("orders.retry")}
          </Button>
        </div>
      )}
      {!orders.isPending && !orders.isError && orders.rows.length === 0 && <p className="text-sm text-dim">{t("orders.empty")}</p>}

      <Panel>
        {orders.rows.length > 0 && (
          <OrderTable
            rows={orders.rows}
            selected={selected}
            selectableFor={canSoldOut}
            onToggle={(id) => setSelected((prev) => toggleSelection(prev, id))}
          />
        )}
        {orders.hasNextPage && (
          <div className="mt-3">
            <Button variant="outline" size="sm" onClick={() => void orders.fetchNextPage()} disabled={orders.isFetchingNextPage}>
              {t("orders.more")}
            </Button>
          </div>
        )}
      </Panel>
    </PageFrame>
  );
}
