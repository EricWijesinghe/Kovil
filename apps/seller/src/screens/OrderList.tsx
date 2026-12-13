import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { getSellerQuality, markSellerOrderPreparing, markSellerOrderSoldOut } from "../api";
import { useAuth } from "../auth";
import { SOLD_OUT_REASONS, soldOutRateLine, type SoldOutReason } from "../cancelRules";
import { useT } from "../i18n";
import { runPerOrder, type RowResult } from "../orderActions";
import { ORDER_PERIODS, periodSince, searchParam, type OrderPeriod } from "../orderListRules";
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
  const [period, setPeriod] = useState<OrderPeriod>("30d");
  const [searchDraft, setSearchDraft] = useState("");
  const [search, setSearch] = useState<string | undefined>(undefined);
  // Period start is fixed when the period is picked, so the query key stays stable across renders.
  const [since, setSince] = useState<string | undefined>(() => periodSince("30d", new Date()));
  const orders = useSellerOrders(status, { since, q: search });
  const refresh = useRefreshSellerData();
  const [selected, setSelected] = useState<ReadonlySet<string>>(new Set());
  const [soldOutOpen, setSoldOutOpen] = useState(false);
  const [soldOutReason, setSoldOutReason] = useState<SoldOutReason>("OUT_OF_STOCK");
  const quality = useQuery({
    queryKey: ["seller", "quality", session?.me.id],
    queryFn: () => getSellerQuality(session!),
    enabled: session !== null && soldOutOpen,
  });
  const rateLine = soldOutRateLine(quality.data);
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
  const onSoldOut = () => session && void runBulk(soldOutIds, (id) => markSellerOrderSoldOut(session, id, soldOutReason));

  return (
    <PageFrame title={t("nav.orders")}>
      <OrderTabs active={tab} />
      <form
        role="search"
        className="mb-3 flex flex-wrap items-center gap-2"
        onSubmit={(e) => {
          e.preventDefault();
          setSearch(searchParam(searchDraft));
        }}
      >
        <select
          aria-label={t("orders.periodLabel")}
          value={period}
          onChange={(e) => {
            const next = e.target.value as OrderPeriod;
            setPeriod(next);
            setSince(periodSince(next, new Date()));
          }}
          className="h-8 rounded-[10px] border border-[#dddddd] bg-white px-2 text-xs"
        >
          {ORDER_PERIODS.map((p) => (
            <option key={p} value={p}>
              {t(`orders.period.${p}`)}
            </option>
          ))}
        </select>
        <input
          type="search"
          aria-label={t("orders.searchLabel")}
          placeholder={t("orders.searchHint")}
          value={searchDraft}
          maxLength={100}
          onChange={(e) => setSearchDraft(e.target.value)}
          className="h-8 w-64 rounded-[10px] border border-[#dddddd] bg-white px-2.5 text-xs"
        />
        <Button type="submit" variant="outline" size="sm">
          {t("orders.search")}
        </Button>
      </form>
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
          <fieldset className="mb-3">
            <legend className="mb-1.5 text-[13px] font-semibold">{t("orders.soldOutReasonLabel")}</legend>
            {SOLD_OUT_REASONS.map((reason) => (
              <label key={reason} className="flex h-9 cursor-pointer items-center gap-2 text-sm">
                <input
                  type="radio"
                  name="soldOutReason"
                  value={reason}
                  checked={soldOutReason === reason}
                  onChange={() => setSoldOutReason(reason)}
                  className="accent-[#111111]"
                />
                {t(`orders.soldOutReason.${reason}`)}
              </label>
            ))}
          </fieldset>
          <p className="mb-3 rounded-[10px] bg-[#FFF6E6] px-3 py-2.5 text-xs leading-5 text-[#7A4A00]">
            {t("orders.soldOutWarning", { limit: rateLine?.limit ?? "10" })}
            {rateLine && <b className="ml-1">{t("orders.soldOutCurrentRate", { rate: rateLine.rate })}</b>}
          </p>
          <div className="flex justify-end gap-2">
            <Button variant="outline" size="sm" onClick={() => setSoldOutOpen(false)}>
              {t("orders.close")}
            </Button>
            <Button variant="danger" size="sm" disabled={busy} onClick={onSoldOut}>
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
