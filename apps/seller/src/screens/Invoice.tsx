import { useState } from "react";
import { checkSellerWaybill, markSellerOrderShipped, type CarrierOption } from "../api";
import { useAuth } from "../auth";
import { useT } from "../i18n";
import { runPerOrder, type RowResult } from "../orderActions";
import {
  carrierLabel,
  invoiceRowStatus,
  rejectionReasonKey,
  shipmentFieldError,
  shortId,
  toShipmentInput,
  type InvoiceRowStatus,
  type ShipmentDraft,
  type WaybillCheckState,
} from "../orderRules";
import { Button } from "../ui/Button";
import { OrderTabs } from "../ui/OrderTabs";
import { PageFrame } from "../ui/PageFrame";
import { Panel } from "../ui/Panel";
import { TextInput } from "../ui/Field";
import { StatusDot, type Tone } from "../ui/StatusDot";
import { useRefreshSellerData, useSellerCarriers, useSellerOrders } from "../useSellerOrders";
import { InvoiceSaveReport, type SavedRow } from "./InvoiceSaveReport";

const EMPTY_DRAFT: ShipmentDraft = { carrier: "", tracking: "" };
const isFilled = (d: ShipmentDraft): boolean => d.carrier.trim() !== "" && d.tracking.trim() !== "";

/** A check already made (or running) for exactly this carrier and waybill; UNAVAILABLE answers may be retried. */
const isSameDraft = (check: WaybillCheckState | undefined, carrier: string, tracking: string): boolean =>
  check !== undefined && check.result !== "UNAVAILABLE" && check.carrier === carrier && check.tracking === tracking;

const SELECT_CLASS = "h-10 w-full rounded-[10px] border bg-canvas px-2 text-sm";

/** Row status: lookup outcomes are dots (조회 성공 green), deadline and refusals are amber/red text as in s-invoice. */
const STATUS_TONE: Readonly<Partial<Record<InvoiceRowStatus, Tone>>> = { found: "green", checking: "grey", typing: "default", unavailable: "grey" };
const STATUS_TEXT: Readonly<Partial<Record<InvoiceRowStatus, string>>> = {
  notFound: "text-[#D92D20]",
  dueSoon: "font-bold text-[#B54708]",
  overdue: "font-bold text-[#D92D20]",
};

/**
 * s-invoice / s-invoice-error: waybill entry for PREPARING groups. Carriers come from the server list; each typed
 * waybill is looked up with the carrier (BR-18) and saving reports refused rows with their reason.
 */
export function InvoiceScreen() {
  const { t, locale } = useT();
  const { session } = useAuth();
  const orders = useSellerOrders("PREPARING");
  const carriers = useSellerCarriers();
  const carrierList: readonly CarrierOption[] = carriers.data ?? [];
  const carrierCodes: ReadonlySet<string> = new Set(carrierList.map((c) => c.code));
  const refresh = useRefreshSellerData();
  const [drafts, setDrafts] = useState<Readonly<Record<string, ShipmentDraft>>>({});
  const [checks, setChecks] = useState<Readonly<Record<string, WaybillCheckState>>>({});
  const [report, setReport] = useState<readonly SavedRow[] | null>(null);
  const [busy, setBusy] = useState(false);

  const draftOf = (id: string): ShipmentDraft => drafts[id] ?? EMPTY_DRAFT;
  const setField = (id: string, field: keyof ShipmentDraft, value: string) =>
    setDrafts((prev) => ({ ...prev, [id]: { ...draftOf(id), [field]: value } }));
  const labelOf = (code: string): string => {
    const option = carrierList.find((c) => c.code === code);
    return option === undefined ? code : carrierLabel(option, locale);
  };
  const reasonOf = (code: string | undefined): string => t(rejectionReasonKey(code));

  /** Looks the draft up with the carrier; a result for an older draft is ignored by invoiceRowStatus. */
  const runCheck = async (id: string) => {
    const draft = draftOf(id);
    if (session === null || shipmentFieldError(draft, carrierCodes) !== null) return;
    const input = toShipmentInput(draft);
    if (isSameDraft(checks[id], draft.carrier, input.trackingNo)) return;
    const pending: WaybillCheckState = { carrier: draft.carrier, tracking: input.trackingNo, result: "PENDING" };
    setChecks((prev) => ({ ...prev, [id]: pending }));
    let result: WaybillCheckState["result"];
    try {
      result = (await checkSellerWaybill(session, input)).result;
    } catch {
      // The save call runs the same lookup and reports its own reason; here the row just says it could not check.
      result = "UNAVAILABLE";
    }
    // A newer draft may have started its own check meanwhile; only the matching one takes the answer.
    setChecks((prev) => (isSameDraft(prev[id], pending.carrier, pending.tracking) ? { ...prev, [id]: { ...pending, result } } : prev));
  };

  const nowMs = Date.now();
  const statusOf = (id: string, shipDueAt: string | null | undefined) => invoiceRowStatus(draftOf(id), checks[id], { shipDueAt }, nowMs);
  const readyIds = orders.rows
    .filter((o) => isFilled(draftOf(o.id)) && shipmentFieldError(draftOf(o.id), carrierCodes) === null && statusOf(o.id, o.shipDueAt) !== "notFound")
    .map((o) => o.id);

  const onSave = async () => {
    if (session === null || readyIds.length === 0) return;
    setBusy(true);
    const sent = new Map(readyIds.map((id) => [id, toShipmentInput(draftOf(id))]));
    const results: readonly RowResult[] = await runPerOrder(readyIds, (id) => markSellerOrderShipped(session, id, sent.get(id)!));
    setReport(results.map((r) => ({ ...r, carrierCode: sent.get(r.id)!.carrierCode, trackingNo: sent.get(r.id)!.trackingNo })));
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

      <InvoiceSaveReport rows={report} labelOf={labelOf} reasonOf={reasonOf} />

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
                <th className="font-semibold">{t("invoice.colStatus")}</th>
              </tr>
            </thead>
            <tbody>
              {orders.rows.map((order) => {
                const draft = draftOf(order.id);
                const touched = draft.carrier !== "" || draft.tracking !== "";
                const error = touched && isFilled(draft) ? shipmentFieldError(draft, carrierCodes) : null;
                const status = statusOf(order.id, order.shipDueAt);
                const code = codeOf(order.id);
                return (
                  <tr key={order.id} className="border-b border-[#f4f4f5] align-top">
                    <td className="py-3 font-mono text-xs" title={order.id}>
                      {shortId(order.id)}
                    </td>
                    <td>{order.items.map((i) => i.productTitle).join(", ")}</td>
                    <td className="pr-2">
                      <select
                        aria-label={t("invoice.colCarrier")}
                        value={draft.carrier}
                        disabled={carriers.data === undefined}
                        aria-invalid={error === "carrier"}
                        className={`${SELECT_CLASS} ${error === "carrier" ? "border-[1.5px] border-[#F04438]" : "border-[#dddddd]"}`}
                        onChange={(e) => setField(order.id, "carrier", e.target.value)}
                        onBlur={() => void runCheck(order.id)}
                      >
                        <option value="">{t("invoice.carrierPlaceholder")}</option>
                        {carrierList.map((c) => (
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
                        invalid={error === "tracking" || status === "notFound"}
                        onChange={(e) => setField(order.id, "tracking", e.target.value)}
                        onBlur={() => void runCheck(order.id)}
                      />
                    </td>
                    <td className="text-xs">
                      <RowStatus status={code === undefined ? status : null} />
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

function RowStatus({ status }: { readonly status: InvoiceRowStatus | null }) {
  const { t } = useT();
  if (status === null) return null;
  const label = t(`invoice.status.${status}`);
  const tone = STATUS_TONE[status];
  if (tone !== undefined) return <StatusDot tone={tone}>{label}</StatusDot>;
  return <span className={STATUS_TEXT[status]}>{label}</span>;
}
