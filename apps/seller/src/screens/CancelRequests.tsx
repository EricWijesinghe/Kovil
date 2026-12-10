import { useState } from "react";
import { approveSellerCancelRequest, rejectSellerCancelRequest, type SellerCancelRequest } from "../api";
import { useAuth } from "../auth";
import { useT } from "../i18n";
import { runPerOrder, type RowResult } from "../orderActions";
import { shortId } from "../orderRules";
import { Button } from "../ui/Button";
import { BatchReport } from "../ui/BatchReport";
import { OrderTabs } from "../ui/OrderTabs";
import { PageFrame } from "../ui/PageFrame";
import { Panel } from "../ui/Panel";
import { useRefreshSellerData, useSellerCancelRequests } from "../useSellerOrders";

/** s-cancel-req: buyer cancel requests on this seller's groups. Approve refunds in full; reject has no body. */
export function CancelRequestsScreen() {
  const { t, locale } = useT();
  const { session } = useAuth();
  const requests = useSellerCancelRequests();
  const refresh = useRefreshSellerData();
  const [report, setReport] = useState<readonly RowResult[] | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);

  const decide = async (request: SellerCancelRequest, action: (id: string) => Promise<void>) => {
    if (session === null) return;
    setBusyId(request.id);
    setReport(await runPerOrder([request.id], action));
    setBusyId(null);
    await refresh();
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
                <th />
              </tr>
            </thead>
            <tbody>
              {rows.map((request) => (
                <tr key={request.id} className="border-b border-[#f4f4f5]">
                  <td className="py-3 font-mono text-xs" title={request.orderId}>{shortId(request.orderId)}</td>
                  <td className="tabular-nums">{new Date(request.requestedAt).toLocaleString(locale === "ko" ? "ko-KR" : "en-US")}</td>
                  <td className="text-xs">{request.reasonCode}</td>
                  <td className="py-2 text-right whitespace-nowrap">
                    <Button size="sm" className="mr-2" disabled={busyId !== null} onClick={() => void decide(request, (id) => approveSellerCancelRequest(session!, id))}>
                      {t("cancels.approve")}
                    </Button>
                    <Button variant="outline" size="sm" disabled={busyId !== null} onClick={() => void decide(request, (id) => rejectSellerCancelRequest(session!, id))}>
                      {t("cancels.reject")}
                    </Button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </Panel>
      )}
    </PageFrame>
  );
}
