import { useQuery } from "@tanstack/react-query";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { LOCALE, t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { Badge, Button, Failed, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import { createChatEscalationApi, type ChatEscalation } from "./chatEscalationApi";
import { byOldestBreach, canJoinChat, hoursSinceDelay } from "./chatEscalationRules";

const chatEscalationApi = createChatEscalationApi(createApiClient(env, navigator.language));
const ESCALATION_PERMISSION = "chat:escalation:read";
const REFRESH_MS = 60_000;

export function ChatEscalationScreen() {
  return <Gate min="STAFF" perm={ESCALATION_PERMISSION}>{() => <ChatEscalationList />}</Gate>;
}

function ChatEscalationList() {
  const queryClient = useQueryClient();
  const queue = useQuery({
    queryKey: ["chat", "escalations"],
    queryFn: () => chatEscalationApi.list(),
    refetchInterval: REFRESH_MS,
  });
  const rows = byOldestBreach(queue.data ?? []);

  return (
    <>
      <PageTitle>{t("chatDeadline.title")}</PageTitle>
      <Muted>{t("chatDeadline.subtitle")}</Muted>
      {queue.isPending ? <Loading label={t("c.loading")} /> : null}
      {queue.isError ? <Failed message={errorMessage(queue.error)} retryLabel={t("c.retry")} onRetry={() => void queue.refetch()} /> : null}
      {queue.data?.length === 0 ? <Muted>{t("chatDeadline.empty")}</Muted> : null}
      <ul className="mt-4 flex flex-col gap-2">
        {rows.map((row) => (
          <li key={row.threadId}>
            <EscalationRow row={row} nowMs={queue.dataUpdatedAt} onJoined={() => void queryClient.invalidateQueries({ queryKey: ["chat", "escalations"] })} />
          </li>
        ))}
      </ul>
    </>
  );
}

function EscalationRow({ row, nowMs, onJoined }: { row: ChatEscalation; nowMs: number; onJoined: () => void }) {
  const join = useMutation({
    mutationFn: () => chatEscalationApi.join(row.threadId),
    onSuccess: onJoined,
  });
  return (
    <Panel className="flex flex-wrap items-center justify-between gap-2">
      <span className="flex flex-col gap-0.5 text-sm">
        <span className="flex items-center gap-2">
          <Badge label={t("chatDeadline.badge")} tone="danger" />
          <span className="font-medium">{t("chatDeadline.threadRef", { id: row.threadId.slice(0, 8) })}</span>
        </span>
        <span className="text-dim">{t("chatDeadline.parties", { buyerId: row.buyerId, sellerId: row.sellerId })}</span>
      </span>
      <span className="flex flex-col items-end gap-0.5 text-xs text-dim">
        <span>{t("chatDeadline.waiting", { hours: hoursSinceDelay(row.delayedAt, nowMs) })}</span>
        <span>{t("chatDeadline.delayedAt", { time: formatTime(row.delayedAt) })}</span>
        {canJoinChat(row) ? (
          <Button variant="trust" disabled={join.isPending} onClick={() => join.mutate()}>{t("chatDeadline.join")}</Button>
        ) : <Badge label={t("chatDeadline.joined")} tone="trust" />}
        {join.isError ? <Muted>{errorMessage(join.error)}</Muted> : null}
      </span>
    </Panel>
  );
}

const formatTime = (iso: string): string =>
  new Intl.DateTimeFormat(LOCALE, { dateStyle: "medium", timeStyle: "short" }).format(new Date(iso));
