import { useState } from "react";
import { markSellerOrderShipped } from "../api";
import { useAuth } from "../auth";
import { useT } from "../i18n";
import { runPerOrder, type RowResult } from "../orderActions";
import { carrierLabel, rejectionReasonKey, shipmentFieldError, shortId, toShipmentInput, type ShipmentDraft } from "../orderRules";
import { Button } from "../ui/Button";
import { BatchReport } from "../ui/BatchReport";
import { OrderTabs } from "../ui/OrderTabs";
import { PageFrame } from "../ui/PageFrame";
import { Panel } from "../ui/Panel";
import { TextInput } from "../ui/Field";
import { useRefreshSellerData, useSellerCarriers, useSellerOrders } from "../useSellerOrders";

const EMPTY_DRAFT: ShipmentDraft = { carrier: "", tracking: "" };
const isFilled = (d: ShipmentDraft): boolean => d.carrier.trim() !== "" && d.tracking.trim() !== "";

const SELECT_CLASS = "h-10 w-full rounded-[10px] border bg-canvas px-2 text-sm";

/** s-invoice / s-invoice-error: waybill entry for PREPARING groups. Carriers come from the server list; a rejected row shows its reason. */
export function InvoiceScreen() {
  const { t, locale } = useT();
  const { session } = useAuth();
  const orders = useSellerOrders("PREPARING");
  const carriers = useSellerCarriers();
  const carrierCodes: ReadonlySet<string> = new Set((carriers.data ?? []).map((c) => c.code));
  const refresh = useRefreshSellerData();
  const [drafts, setDrafts] = useState<Readonly<Record<string, ShipmentDraft>>>({});
  const [report, setReport] = useState<readonly RowResult[] | null>(null);
  const [busy, setBusy] = useState(false);

  const draftOf = (id: string): ShipmentDraft => drafts[id] ?? EMPTY_DRAFT;
  const setField = (id: string, field: keyof ShipmentDraft, value: string) =>
    setDrafts((prev) => ({ ...prev, [id]: { ...draftOf(id), [field]: value } }));

  const readyIds = orders.rows.filter((o) => isFilled(draftOf(o.id)) && shipmentFieldError(draftOf(o.id), carrierCodes) === null).map((o) => o.id);
  const reasonOf = (code: string | undefined): string => t(rejectionReasonKey(code));

  const onSave = async () => {
    if (session === null || readyIds.length === 0) return;
    setBusy(true);
    const results = await runPerOrder(readyIds, (id) => markSellerOrderShipped(session, id, toShipmentInput(draftOf(id))));
    setReport(results);
    setDrafts((prev) => {
      const next = { ...prev };
      for (const r of results) if (r.ok) delete next[r.id];
      return next;
    });
    setBusy(false);
    await refresh();
  };

  const codeOf = (id: string): string | undefined => report?.find((r) => r.id === id && !r.ok)?.code;

  return (
    <PageFrame title={t("nav.orders")}>
      <OrderTabs active="invoice" />
      <div className="mb-3.5 flex justify-end">
        <Button size="sm" disabled={readyIds.length === 0 || busy} onClick={() => void onSave()}>
          {t("invoice.save", { count: readyIds.length })}
        </Button>
      </div>

      <BatchReport results={report} describe={reasonOf} />

      {carriers.isError && (
        <div role="alert" className="mb-3 flex items-center gap-3 text-sm text-red-600">
          {t("invoice.carriersError")}
          <Button variant="outline" size="sm" onClick={() => void carriers.refetch()}>
            {t("orders.retry")}
          </Button>
        </div>
      )}

      {orders.isError && (
        <div role="alert" className="mb-3 flex items-center gap-3 text-sm text-red-600">
          {t("orders.loadError")}
          <Button variant="outline" size="sm" onClick={() => void orders.refetch()}>
            {t("orders.retry")}
          </Button>
        </div>
      )}
      {!orders.isPending && !orders.isError && orders.rows.length === 0 && <p className="text-sm text-dim">{t("invoice.empty")}</p>}

      <Panel>
        {orders.rows.length > 0 && (
          <table className="w-full border-collapse text-left text-sm">
            <thead>
              <tr className="border-b border-rule text-[13px] text-[#666666]">
                <th className="py-2 font-semibold">{t("orders.colOrderNo")}</th>
                <th className="font-semibold">{t("orders.colItems")}</th>
                <th className="font-semibold">{t("invoice.colCarrier")}</th>
                <th className="font-semibold">{t("invoice.colTracking")}</th>
                <th className="font-semibold">{t("invoice.colResult")}</th>
              </tr>
            </thead>
            <tbody>
              {orders.rows.map((order) => {
                const draft = draftOf(order.id);
                const touched = draft.carrier !== "" || draft.tracking !== "";
                const error = touched ? shipmentFieldError(draft, carrierCodes) : null;
                const code = codeOf(order.id);
                return (
                  <tr key={order.id} className="border-b border-[#f4f4f5] align-top">
                    <td className="py-3 font-mono text-xs" title={order.id}>{shortId(order.id)}</td>
                    <td>{order.items.map((i) => i.productTitle).join(", ")}</td>
                    <td className="pr-2">
                      <select
                        aria-label={t("invoice.colCarrier")}
                        value={draft.carrier}
                        disabled={carriers.data === undefined}
                        aria-invalid={error === "carrier"}
                        className={`${SELECT_CLASS} ${error === "carrier" ? "border-[1.5px] border-[#F04438]" : "border-[#dddddd]"}`}
                        onChange={(e) => setField(order.id, "carrier", e.target.value)}
                      >
                        <option value="">{t("invoice.carrierPlaceholder")}</option>
                        {(carriers.data ?? []).map((c) => (
                          <option key={c.code} value={c.code}>
                            {carrierLabel(c, locale)}
                          </option>
                        ))}
                      </select>
                    </td>
                    <td className="pr-2">
                      <TextInput
                        aria-label={t("invoice.colTracking")}
                        value={draft.tracking}
                        invalid={error === "tracking"}
                        onChange={(e) => setField(order.id, "tracking", e.target.value)}
                      />
                    </td>
                    <td className="text-xs">
                      {error !== null && <span className="text-[#D92D20]">{t(`invoice.invalid.${error}`)}</span>}
                      {code !== undefined && <span className="text-[#D92D20]">{t("invoice.rejected", { reason: reasonOf(code) })}</span>}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}
      </Panel>
    </PageFrame>
  );
}
