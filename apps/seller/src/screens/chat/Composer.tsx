import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { sendChatMessage } from "../../chatApi";
import { chipLabel, insertReply, listQuickReplies } from "../../quickReplies";
import { useT } from "../../i18n";
import type { SellerSession } from "../../session";
import { Button } from "../../ui/Button";
import { QuickReplyManager } from "./QuickReplyManager";

const MAX_BODY = 2000;

/** Prototype composer: quick-reply chips (S-26), Korean in, the server translates to the buyer's language (C-32). */
export function Composer({ session, threadId }: { readonly session: SellerSession; readonly threadId: string }) {
  const { t } = useT();
  const queryClient = useQueryClient();
  const [draft, setDraft] = useState("");
  const [managing, setManaging] = useState(false);
  const replies = useQuery({
    queryKey: ["seller", "quick-replies", session.me.id],
    queryFn: () => listQuickReplies(session),
  });
  const send = useMutation({
    mutationFn: (body: string) => sendChatMessage(session, threadId, body),
    onSuccess: () => {
      setDraft("");
      return queryClient.invalidateQueries({ queryKey: ["seller", "chat"] });
    },
  });
  const text = draft.trim();
  const canSend = text.length > 0 && text.length <= MAX_BODY && !send.isPending;

  return (
    <form
      className="flex flex-col gap-2 border-t border-[#eee] p-3"
      onSubmit={(e) => {
        e.preventDefault();
        if (canSend) send.mutate(text);
      }}
    >
      <div className="flex flex-wrap items-center gap-1.5">
        {(replies.data ?? []).map((reply) => (
          <button
            key={reply.id}
            type="button"
            title={reply.body}
            onClick={() => setDraft((prev) => insertReply(prev, reply.body).slice(0, MAX_BODY))}
            className="h-7 rounded-full border border-[#dddddd] bg-white px-2.5 text-xs"
          >
            {chipLabel(reply.body)}
          </button>
        ))}
        <button type="button" onClick={() => setManaging((v) => !v)} className="text-xs text-[#555555] underline">
          {t("chat.quick.manage")}
        </button>
      </div>
      {managing && <QuickReplyManager session={session} replies={replies.data ?? []} onClose={() => setManaging(false)} />}
      <textarea
        aria-label={t("chat.composerLabel")}
        value={draft}
        maxLength={MAX_BODY}
        onChange={(e) => setDraft(e.target.value)}
        placeholder={t("chat.composerHint")}
        rows={2}
        className="resize-none rounded-[10px] border border-[#dddddd] bg-canvas p-2.5 text-sm"
      />
      <div className="flex items-center justify-between">
        {send.isError ? (
          <span role="alert" className="text-xs text-red-600">
            {t("chat.sendError")}
          </span>
        ) : (
          <span />
        )}
        <Button type="submit" size="sm" disabled={!canSend}>
          {t("chat.send")}
        </Button>
      </div>
    </form>
  );
}
