import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { errorMessage } from "../api/errors";
import { t } from "../i18n/useT";
import { Badge, Button, Failed, Loading, Muted, Panel, TextArea, Field } from "../ui/primitives";
import { STAFF_STATUSES, type StaffStatus, type SupportApi } from "./supportApi";
import { assigneeInput, canStaffReply } from "./supportRules";

interface Props {
  ticketId: string;
  api: SupportApi;
}

/** Thread, reply, status and assignment for one ticket. Every write refreshes the queue. */
export function SupportTicketPanel({ ticketId, api }: Props) {
  const qc = useQueryClient();
  const [reply, setReply] = useState("");
  const [status, setStatus] = useState<StaffStatus>("IN_PROGRESS");
  const [assignee, setAssignee] = useState("");
  const detail = useQuery({ queryKey: ["support", "detail", ticketId], queryFn: () => api.detail(ticketId) });
  const refresh = () => {
    void qc.invalidateQueries({ queryKey: ["support"] });
  };
  const replyMutation = useMutation({
    mutationFn: () => api.reply(ticketId, reply.trim()),
    onSuccess: () => {
      setReply("");
      refresh();
    },
  });
  const statusMutation = useMutation({ mutationFn: () => api.setStatus(ticketId, status), onSuccess: refresh });
  const assignMutation = useMutation({
    mutationFn: () => api.assign(ticketId, assigneeInput(assignee)),
    onSuccess: () => {
      setAssignee("");
      refresh();
    },
  });

  if (detail.isPending) return <Loading label={t("c.loading")} />;
  if (detail.isError) return <Failed message={errorMessage(detail.error)} retryLabel={t("c.retry")} onRetry={() => void detail.refetch()} />;
  const { ticket } = detail.data.ticket;
  const open = canStaffReply(ticket.status);
  return (
    <Panel className="flex flex-col gap-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h2 className="text-lg font-semibold">{ticket.subject}</h2>
        <Badge label={t(`support.status.${ticket.status}`)} />
      </div>
      <Muted>{t("support.queue.resolutionDue", { date: ticket.resolutionDueAt.slice(0, 16) })}</Muted>
      <ol className="flex flex-col gap-2">
        {detail.data.messages.map((m) => (
          <li key={m.id} className="rounded bg-black/[0.03] p-3 text-sm">
            <span className="block text-xs text-faint">{t(`support.author.${m.authorSide}`)} · {m.createdAt.slice(0, 16)}</span>
            {m.body}
          </li>
        ))}
      </ol>
      {open ? (
        <form className="flex flex-col gap-2" onSubmit={(e) => { e.preventDefault(); if (reply.trim()) replyMutation.mutate(); }}>
          <TextArea label={t("support.queue.replyLabel")} value={reply} onChange={(e) => setReply(e.target.value)} />
          <Button type="submit" disabled={replyMutation.isPending || reply.trim().length === 0}>{t("support.queue.reply")}</Button>
          {replyMutation.isError ? <Muted>{errorMessage(replyMutation.error)}</Muted> : null}
        </form>
      ) : null}
      <div className="flex flex-wrap items-end gap-3">
        <label className="flex flex-col text-sm">
          {t("support.queue.setStatus")}
          <select aria-label={t("support.queue.setStatus")} value={status} onChange={(e) => setStatus(e.target.value as StaffStatus)} className="rounded bg-black/[0.05] p-2">
            {STAFF_STATUSES.map((s) => <option key={s} value={s}>{t(`support.status.${s}`)}</option>)}
          </select>
        </label>
        <Button variant="ghost" onClick={() => statusMutation.mutate()} disabled={statusMutation.isPending}>{t("support.queue.applyStatus")}</Button>
      </div>
      <div className="flex flex-wrap items-end gap-3">
        <Field label={t("support.queue.assigneeLabel")} hint={t("support.queue.assigneeHint")} value={assignee} onChange={(e) => setAssignee(e.target.value)} />
        <Button variant="ghost" onClick={() => assignMutation.mutate()} disabled={assignMutation.isPending}>{t("support.queue.assign")}</Button>
      </div>
      {assignMutation.isError ? <Muted>{errorMessage(assignMutation.error)}</Muted> : null}
    </Panel>
  );
}
