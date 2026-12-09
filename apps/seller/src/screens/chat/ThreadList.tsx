import type { UseQueryResult } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import type { ChatThread } from "../../chatApi";
import { formatDeadline, pickClaim } from "../../claimRules";
import { useT } from "../../i18n";
import type { SellerReturn } from "../../returnsApi";
import type { ThreadTab } from "./ChatPage";

const TABS: readonly { readonly key: ThreadTab; readonly label: string }[] = [
  { key: "all", label: "chat.tab.all" },
  { key: "waiting", label: "chat.tab.waiting" },
  { key: "claim", label: "chat.tab.claim" },
];

/** Prototype `.cl0`: tabs over the thread list. Tabs are derived from thread data only. */
export function ThreadList({
  threads,
  returns,
  selectedId,
  meId,
  tab,
  onTab,
}: {
  readonly threads: UseQueryResult<readonly ChatThread[]>;
  readonly returns: readonly SellerReturn[];
  readonly selectedId: string | undefined;
  readonly meId: string;
  readonly tab: ThreadTab;
  readonly onTab: (next: ThreadTab) => void;
}) {
  const { t } = useT();
  const all = threads.data ?? [];
  const claimOf = (thread: ChatThread) => pickClaim(returns, thread.orderId);
  const waiting = all.filter((th) => th.lastMessageSenderId !== null && String(th.lastMessageSenderId) !== meId);
  const withClaim = all.filter((th) => claimOf(th) !== undefined);
  const visible = tab === "waiting" ? waiting : tab === "claim" ? withClaim : all;
  const counts = { all: all.length, waiting: waiting.length, claim: withClaim.length };

  return (
    <nav aria-label={t("chat.threadsLabel")} className="overflow-y-auto border-r border-[#eee]">
      <div role="tablist" className="flex gap-1 border-b border-[#e5e5e5] px-2">
        {TABS.map((item) => (
          <button
            key={item.key}
            type="button"
            role="tab"
            aria-selected={tab === item.key}
            onClick={() => onTab(item.key)}
            className={`px-2.5 py-2.5 text-[13px] ${tab === item.key ? "font-bold text-ink shadow-[inset_0_-2px_#111]" : "text-[#777777]"}`}
          >
            {t(item.label, { count: counts[item.key] })}
          </button>
        ))}
      </div>
      {threads.isPending && <p className="px-4 py-3 text-sm text-dim">{t("chat.loading")}</p>}
      {threads.isError && (
        <p role="alert" className="px-4 py-3 text-sm text-red-600">
          {t("chat.loadError")}
        </p>
      )}
      {threads.isSuccess && visible.length === 0 && <p className="px-4 py-3 text-sm text-dim">{t("chat.empty")}</p>}
      {visible.map((th) => (
        <Link
          key={th.id}
          to="/chat/$threadId"
          params={{ threadId: th.id }}
          aria-current={th.id === selectedId ? "true" : undefined}
          className={`block border-b border-[#f4f4f5] px-3.5 py-3 ${th.id === selectedId ? "bg-[#f5f5f5]" : "hover:bg-[#fafafa]"}`}
        >
          <span className="flex items-center gap-1.5">
            <b className="truncate text-sm">{th.counterpartName}</b>
            {claimOf(th) !== undefined && <Badge>{t("chat.claimBadge")}</Badge>}
            {th.delayedAt !== null && <Badge>{t("chat.delayed")}</Badge>}
            {th.unreadCount > 0 && <span className="ml-auto rounded-full bg-ink px-1.5 text-[11px] font-bold text-white">{th.unreadCount}</span>}
          </span>
          <span className="mt-0.5 block truncate text-[13px] text-[#666]">{th.lastMessage ?? t("chat.noMessages")}</span>
          <small className="text-xs text-[#999]">{formatDeadline(th.lastMessageAt)}</small>
        </Link>
      ))}
    </nav>
  );
}

function Badge({ children }: { readonly children: string }) {
  return <span className="rounded bg-[#f0f0f0] px-1.5 py-px text-[11px] font-bold text-[#444]">{children}</span>;
}
