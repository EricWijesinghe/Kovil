import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { LOCALE, t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Button, Failed, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import { createChatEscalationApi, type ChatEscalation, type ChatMessage, type SellerContact } from "./chatEscalationApi";
import { byOldestBreach, hoursSinceDelay } from "./chatEscalationRules";

const chatEscalationApi = createChatEscalationApi(createApiClient(env, navigator.language));
const ESCALATION_PERMISSION = "chat:escalation:read";
const REFRESH_MS = 60_000;

export function ChatEscalationScreen() {
  return <Gate min="STAFF" perm={ESCALATION_PERMISSION}>{() => <ChatEscalationList />}</Gate>;
}

/** Tabs of the CS chat queue. Help requests live in the claims screen (same queue, other data). */
function ChatEscalationList() {
  const [joinedId, setJoinedId] = useState<string>();
  const queue = useQuery({
    queryKey: ["chat", "escalations"],
    queryFn: () => chatEscalationApi.list(),
    refetchInterval: REFRESH_MS,
  });
  const rows = byOldestBreach(queue.data ?? []);
  const nowMs = queue.dataUpdatedAt;

  return (
    <>
      <PageTitle>{t("chatDeadline.title")}</PageTitle>
      <Muted>{t("chatDeadline.subtitle")}</Muted>
      <div className="mb-4 mt-4 flex flex-wrap gap-2" role="tablist">
        <Button variant="primary" role="tab" aria-selected="true">{t("chatDeadline.tab.overdue")}</Button>
        <Link to="/claims" className="glass min-h-11 rounded-xl px-4 py-2.5 font-semibold">{t("chatDeadline.tab.help")}</Link>
      </div>
      {queue.isPending ? <Loading label={t("c.loading")} /> : null}
      {queue.isError ? <Failed message={errorMessage(queue.error)} retryLabel={t("c.retry")} onRetry={() => void queue.refetch()} /> : null}
      {queue.data?.length === 0 ? <Muted>{t("chatDeadline.empty")}</Muted> : null}
      <ul className="flex flex-col gap-2">
        {rows.map((row) => (
          <li key={row.threadId}>
            <EscalationRow
              row={row}
              nowMs={nowMs}
              joined={joinedId === row.threadId}
              onToggle={() => setJoinedId(joinedId === row.threadId ? undefined : row.threadId)}
            />
          </li>
        ))}
      </ul>
    </>
  );
}

function EscalationRow({ row, nowMs, joined, onToggle }: { row: ChatEscalation; nowMs: number; joined: boolean; onToggle: () => void }) {
  const [calling, setCalling] = useState(false);
  return (
    <Panel className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <span className="flex flex-col gap-0.5 text-sm">
          <span className="flex items-center gap-2">
            <Badge label={t("chatDeadline.badge")} tone="danger" />
            <span className="font-medium">{t("chatDeadline.threadRef", { id: row.threadId.slice(0, 8) })}</span>
          </span>
          <span className="text-dim">{t("chatDeadline.parties", { buyerId: row.buyerId, sellerId: row.sellerId })}</span>
        </span>
        <span className="flex flex-col items-end gap-0.5 text-xs text-dim">
          <span className="tabular-nums">{t("chatDeadline.waiting", { hours: hoursSinceDelay(row.delayedAt, nowMs) })}</span>
          <span>{t("chatDeadline.delayedAt", { time: formatTime(row.delayedAt) })}</span>
        </span>
        <span className="flex gap-2">
          <Button variant="ghost" aria-expanded={calling} onClick={() => setCalling(!calling)}>{t("chatDeadline.callSeller")}</Button>
          <Button variant="ghost" aria-expanded={joined} onClick={onToggle}>{t("chatDeadline.join")}</Button>
        </span>
      </div>
      {calling ? <SellerPhone sellerId={row.sellerId} /> : null}
      {joined ? <ThreadMessages threadId={row.threadId} /> : null}
    </Panel>
  );
}

function SellerPhone({ sellerId }: { sellerId: number }) {
  const q = useQuery({ queryKey: ["chat", "seller-contact", sellerId], queryFn: () => chatEscalationApi.sellerContact(sellerId) });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  return <SellerPhoneLine contact={q.data} />;
}

function SellerPhoneLine({ contact }: { contact: SellerContact }) {
  return contact.phone ? (
    <a href={`tel:${contact.phone}`} className="text-sm font-medium tabular-nums underline">
      {t("chatDeadline.sellerPhone", { phone: contact.phone })}
    </a>
  ) : (
    <Muted>{t("chatDeadline.noSellerPhone")}</Muted>
  );
}

function ThreadMessages({ threadId }: { threadId: string }) {
  const q = useQuery({
    queryKey: ["chat", "escalation-messages", threadId],
    queryFn: () => chatEscalationApi.messages(threadId),
  });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  if (q.data.length === 0) return <Muted>{t("chatDeadline.noMessages")}</Muted>;
  return (
    <ol aria-label={t("chatDeadline.messages")} className="flex max-h-80 flex-col gap-2 overflow-y-auto text-sm">
      {q.data.map((m: ChatMessage) => (
        <li key={m.id} className="rounded-lg bg-black/[0.04] p-2">
          <span className="block text-xs text-dim tabular-nums">
            {t("chatDeadline.sender", { id: m.senderId })} · {formatTime(m.createdAt)}
          </span>
          <span className="whitespace-pre-wrap">{m.body}</span>
        </li>
      ))}
    </ol>
  );
}

const formatTime = (iso: string): string =>
  new Intl.DateTimeFormat(LOCALE, { dateStyle: "medium", timeStyle: "short" }).format(new Date(iso));
