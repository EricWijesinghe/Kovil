import { formatDeadline } from "../../claimRules";
import type { ChatThread } from "../../chatApi";
import { useT } from "../../i18n";

/** Prototype chat side panel, limited to fields the thread API returns (no product name or buyer country yet). */
export function SidePanel({ thread }: { readonly thread: ChatThread | undefined }) {
  const { t } = useT();
  if (thread === undefined) return <p className="text-sm text-dim">{t("chat.selectThread")}</p>;
  const rows: readonly [string, string][] = [
    [t("chat.side.order"), thread.orderId === null ? t("chat.side.none") : thread.orderId.slice(0, 8)],
    [t("chat.side.reply"), thread.delayedAt === null ? t("chat.side.onTime") : t("chat.side.delayed", { at: formatDeadline(thread.delayedAt) })],
    [t("chat.side.last"), formatDeadline(thread.lastMessageAt)],
  ];
  return (
    <section className="rounded-xl border border-rule bg-canvas p-4">
      <h2 className="m-0 mb-3 text-[15px] font-bold">{t("chat.side.title")}</h2>
      <dl className="m-0 grid grid-cols-[90px_1fr] gap-y-2 text-sm">
        {rows.map(([label, value]) => (
          <div key={label} className="contents">
            <dt className="text-[#777]">{label}</dt>
            <dd className="m-0">{value}</dd>
          </div>
        ))}
      </dl>
    </section>
  );
}
