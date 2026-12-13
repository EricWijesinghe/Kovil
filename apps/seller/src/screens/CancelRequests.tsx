import { useState } from "react";
import { approveSellerCancelRequest, rejectSellerCancelRequest, type SellerCancelRequest } from "../api";
import { useAuth } from "../auth";
import { cancelReasonKey, canRejectCancel, rejectTrackingValid } from "../cancelRules";
import { Field, TextInput } from "../ui/Field";
import { useT } from "../i18n";
import { runPerOrder, type RowResult } from "../orderActions";
import { shortId } from "../orderRules";
import { Button } from "../ui/Button";
import { BatchReport } from "../ui/BatchReport";
import { OrderTabs } from "../ui/OrderTabs";
import { PageFrame } from "../ui/PageFrame";
import { Panel } from "../ui/Panel";
import { useRefreshSellerData, useSellerCancelRequests } from "../useSellerOrders";

/** s-cancel-req: buyer cancel requests on this seller's groups. Approve refunds in full; reject only after shipment, citing the tracking number. */
export function CancelRequestsScreen() {
  const { t, locale } = useT();
  const { session } = useAuth();
  const requests = useSellerCancelRequests();
  const refresh = useRefreshSellerData();
  const [report, setReport] = useState<readonly RowResult[] | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [rejecting, setRejecting] = useState<SellerCancelRequest | null>(null);
  const [trackingNo, setTrackingNo] = useState("");

  const decide = async (request: SellerCancelRequest, action: (id: string) => Promise<void>) => {
    if (session === null) return;
    setBusyId(request.id);
    setReport(await runPerOrder([request.id], action));
    setBusyId(null);
    setRejecting(null);
    setTrackingNo("");
    await refresh();
  };

  const openReject = (request: SellerCancelRequest) => {
    setRejecting(request);
    setTrackingNo("");
  };

  const rows: readonly SellerCancelRequest[] = requests.data ?? [];

  return (
    <PageFrame title={t("nav.orders")}>
      <OrderTabs active="cancels" />
      <BatchReport results={report} />

      {requests.isError && (
        <div role="alert" className="mb-3 flex items-center gap-3 text-sm text-red-600">
          {t("cancels.loadError")}
          <Button variant="outline" size="sm" onClick={() => void requests.refetch()}>
            {t("orders.retry")}
          </Button>
        </div>
      )}
      {!requests.isPending && !requests.isError && rows.length === 0 && <p className="text-sm text-dim">{t("cancels.empty")}</p>}

      {rows.length > 0 && (
        <Panel>
          <table className="w-full border-collapse text-left text-sm">
            <thead>
              <tr className="border-b border-rule text-[13px] text-[#666666]">
                <th className="py-2 font-semibold">{t("orders.colOrderNo")}</th>
                <th className="font-semibold">{t("cancels.colRequestedAt")}</th>
                <th className="font-semibold">{t("cancels.colReason")}</th>
                <th className="font-semibold">{t("cancels.colStatus")}</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {rows.map((request) => (
                <tr key={request.id} className="border-b border-[#f4f4f5]">
                  <td className="py-3 font-mono text-xs" title={request.orderId}>{shortId(request.orderId)}</td>
                  <td className="tabular-nums">{new Date(request.requestedAt).toLocaleString(locale === "ko" ? "ko-KR" : "en-US")}</td>
                  <td className="text-xs">{t(cancelReasonKey(request.reasonCode))}</td>
                  <td className="text-xs">{t(request.shipped ? "cancels.statusShipped" : "cancels.statusPreparing")}</td>
                  <td className="py-2 text-right whitespace-nowrap">
                    <Button size="sm" className="mr-2" disabled={busyId !== null} onClick={() => void decide(request, (id) => approveSellerCancelRequest(session!, id))}>
                      {t("cancels.approve")}
                    </Button>
                    <Button
                      variant="outline"
                      size="sm"
                      disabled={busyId !== null || !canRejectCancel(request)}
                      title={canRejectCancel(request) ? undefined : t("cancels.rejectNeedsShipment")}
                      onClick={() => openReject(request)}
                    >
                      {t("cancels.reject")}
                    </Button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </Panel>
      )}

      {rejecting && (
        <Panel title={t("cancels.rejectTitle")} className="border-[#111111]">
          <p className="mb-3 text-xs text-dim">{shortId(rejecting.orderId)}</p>
          <div className="grid gap-3 md:grid-cols-2">
            <Field label={<>{t("cancels.rejectReason")} <span className="text-[#F04438]">*</span></>}>
              <select className="h-10 w-full rounded-[10px] border border-[#dddddd] bg-white px-3 text-sm" value="ALREADY_SHIPPED" disabled>
                <option value="ALREADY_SHIPPED">{t("cancels.rejectReasonShipped")}</option>
              </select>
            </Field>
            <Field label={<>{t("cancels.trackingNo")} <span className="text-[#F04438]">*</span></>} hint={t("cancels.trackingHelp")}>
              <TextInput
                value={trackingNo}
                inputMode="numeric"
                autoComplete="off"
                onChange={(event) => setTrackingNo(event.target.value)}
              />
            </Field>
          </div>
          <div className="mt-3 flex justify-end gap-2">
            <Button variant="outline" size="sm" onClick={() => setRejecting(null)}>
              {t("orders.close")}
            </Button>
            <Button
              size="sm"
              disabled={busyId !== null || !rejectTrackingValid(trackingNo)}
              onClick={() => void decide(rejecting, (id) => rejectSellerCancelRequest(session!, id, trackingNo))}
            >
              {t("cancels.rejectConfirm")}
            </Button>
          </div>
        </Panel>
      )}
    </PageFrame>
  );
}
