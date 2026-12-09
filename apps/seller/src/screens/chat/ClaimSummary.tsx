import { formatDeadline } from "../../claimRules";
import { useT } from "../../i18n";
import type { SellerReturn } from "../../returnsApi";
import { StatusDot, type Tone } from "../../ui/StatusDot";

const STATUS_TONE: Record<SellerReturn["status"], Tone> = {
  REQUESTED: "amber",
  REJECTED: "grey",
  APPROVED: "blue",
  PICKUP_SCHEDULED: "blue",
  RECEIVED: "blue",
  COMPLETED: "green",
  INSPECTION_FAILED: "grey",
};

const won = (krw: number): string => `₩${krw.toLocaleString("ko-KR")}`;

/** Prototype `.sumc`: the claim as a Korean summary card. Only fields the seller API returns are shown. */
export function ClaimSummary({ claim }: { readonly claim: SellerReturn }) {
  const { t } = useT();
  const rows: [string, string][] = [
    [t("claim.field.order"), claim.orderId.slice(0, 8)],
    [t("claim.field.kind"), t(`claim.kind.${claim.kind}`)],
    [t("claim.field.reason"), t(`claim.reason.${claim.reasonCode}`)],
    [t("claim.field.qty"), String(claim.qty)],
    [t("claim.field.requested"), formatDeadline(claim.requestedAt)],
  ];
  if (claim.helpEscalationDueAt !== null) rows.push([t("claim.field.helpDue"), formatDeadline(claim.helpEscalationDueAt)]);
  if (claim.refundAmountKrw !== null) rows.push([t("claim.field.refund"), won(claim.refundAmountKrw)]);
  if (claim.rejectReason !== null) rows.push([t("claim.field.rejectReason"), claim.rejectReason]);

  return (
    <div className="max-w-[420px] self-start rounded-xl border border-rule bg-canvas p-4">
      <div className="mb-3 flex items-center justify-between gap-2">
        <b className="text-sm">{t("claim.summaryTitle")}</b>
        <StatusDot tone={STATUS_TONE[claim.status]}>{t(`claim.status.${claim.status}`)}</StatusDot>
      </div>
      <dl className="m-0 grid grid-cols-[90px_1fr] gap-y-2 text-sm">
        {rows.map(([label, value]) => (
          <div key={label} className="contents">
            <dt className="text-[#777]">{label}</dt>
            <dd className="m-0 break-words">{value}</dd>
          </div>
        ))}
      </dl>
    </div>
  );
}
