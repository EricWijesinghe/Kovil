import { Link } from "@tanstack/react-router";
import { LOCALE, t } from "../i18n/useT";
import type { ReturnClaim } from "../claims/claimApi";
import { hoursSinceDelay } from "./chatEscalationRules";
import type { ChatEscalation } from "./chatEscalationApi";

const LINK_OUTLINE = "inline-flex items-center rounded-md border border-[#cccccc] bg-white px-2.5 py-1 text-sm text-ink hover:bg-black/[0.03]";
const LINK_BLACK = "inline-flex items-center rounded-md bg-action px-2.5 py-1 text-sm text-white hover:brightness-125";
const HEAD = "border-b border-hairline py-2 pr-3 text-left font-medium text-dim";
const CELL = "border-b border-hairline py-2.5 pr-3 align-middle";

/** Overdue chats (A-15). Only real fields are shown; name, country and first message are not in the API yet and show a dash. */
export function OverdueTable({ rows, nowMs }: { rows: readonly ChatEscalation[]; nowMs: number }) {
  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-[640px] border-collapse text-sm">
        <thead>
          <tr>
            <th className={HEAD}>{t("chatDeadline.col.lastMessage")}</th>
            <th className={HEAD}>{t("chatDeadline.col.buyer")}</th>
            <th className={HEAD}>{t("chatDeadline.col.seller")}</th>
            <th className={HEAD}>{t("chatDeadline.col.firstMessage")}</th>
            <th className={HEAD}>{t("chatDeadline.col.overdue")}</th>
            <th className={HEAD}>{t("chatDeadline.col.actions")}</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <OverdueRow key={row.threadId} row={row} nowMs={nowMs} />
          ))}
        </tbody>
      </table>
    </div>
  );
}

function OverdueRow({ row, nowMs }: { row: ChatEscalation; nowMs: number }) {
  return (
    <tr>
      <td className={`${CELL} tabular-nums text-dim`}>{row.lastMessageAt ? formatTime(row.lastMessageAt) : "—"}</td>
      <td className={`${CELL} tabular-nums`}>{t("chatDeadline.partyId", { id: row.buyerId })}</td>
      <td className={`${CELL} tabular-nums`}>{t("chatDeadline.partyId", { id: row.sellerId })}</td>
      <td className={`${CELL} text-dim`}>—</td>
      <td className={`${CELL} font-bold text-urgency-text tabular-nums`}>
        {t("chatDeadline.overdueHours", { hours: hoursSinceDelay(row.delayedAt, nowMs) })}
      </td>
      <td className={CELL}>
        <span className="flex flex-wrap gap-2">
          {row.sellerPublicId ? (
            <Link to="/sellers/$id" params={{ id: row.sellerPublicId }} className={LINK_OUTLINE}>
              {t("chatDeadline.callSeller")}
            </Link>
          ) : null}
          <Link to="/chat/escalations/$threadId" params={{ threadId: row.threadId }} className={LINK_BLACK}>
            {t("chatDeadline.join")}
          </Link>
        </span>
      </td>
    </tr>
  );
}

/** Help requests (도움 요청). Each row opens the claim for mediation. */
export function HelpTable({ claims }: { claims: readonly ReturnClaim[] }) {
  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-[480px] border-collapse text-sm">
        <thead>
          <tr>
            <th className={HEAD}>{t("chatDeadline.col.claim")}</th>
            <th className={HEAD}>{t("chatDeadline.col.seller")}</th>
            <th className={HEAD}>{t("claim.q.reason")}</th>
            <th className={HEAD}>{t("chatDeadline.col.actions")}</th>
          </tr>
        </thead>
        <tbody>
          {claims.map((c) => (
            <tr key={c.id}>
              <td className={`${CELL} tabular-nums`}>{c.id.slice(0, 8)}</td>
              <td className={`${CELL} tabular-nums`}>{t("chatDeadline.partyId", { id: c.sellerId })}</td>
              <td className={CELL}>{t(`claim.reason.${c.reasonCode}`)}</td>
              <td className={CELL}>
                <Link to="/claims/$id" params={{ id: c.id }} className={LINK_BLACK}>
                  {t("chatDeadline.mediate")}
                </Link>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

const formatTime = (iso: string): string =>
  new Intl.DateTimeFormat(LOCALE, { dateStyle: "medium", timeStyle: "short" }).format(new Date(iso));
