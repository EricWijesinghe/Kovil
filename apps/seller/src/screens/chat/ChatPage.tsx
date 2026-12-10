import { useEffect, useState } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { markChatRead } from "../../chatApi";
import { useT } from "../../i18n";
import { pickClaim } from "../../claimRules";
import type { SellerSession } from "../../session";
import { PageFrame } from "../../ui/PageFrame";
import { ClaimPanel } from "./ClaimPanel";
import { Conversation } from "./Conversation";
import { SidePanel } from "./SidePanel";
import { ThreadList } from "./ThreadList";
import { useChatMessages, useChatThreads, useSellerReturns } from "./queries";

export type ChatMode = "chat" | "claim" | "reject" | "approve" | "confirm";

/** Prototype `.chat3`: thread list, conversation, side panel. The claim modes swap the side panel for the claim steps. */
export function ChatPage({ session, threadId, mode }: { readonly session: SellerSession; readonly threadId: string | undefined; readonly mode: ChatMode }) {
  const { t, locale } = useT();
  const threads = useChatThreads(session, locale);
  const returns = useSellerReturns(session);
  const messages = useChatMessages(session, threadId, locale);
  const [tab, setTab] = useState<ThreadTab>("all");
  const thread = threads.data?.find((row) => row.id === threadId);
  const claim = pickClaim(returns.data ?? [], thread?.orderId ?? null);
  useMarkRead(session, threadId);

  return (
    <PageFrame title={t("chat.title")}>
      <div className="grid h-[650px] grid-cols-[260px_1fr_280px] overflow-hidden rounded-xl border border-rule bg-canvas">
        <ThreadList
          threads={threads}
          returns={returns.data ?? []}
          selectedId={threadId}
          meId={session.me.id}
          tab={tab}
          onTab={setTab}
        />
        <Conversation
          session={session}
          thread={thread}
          messages={messages}
          claim={claim}
          showClaim={mode !== "chat"}
          threadId={threadId}
        />
        <aside className="overflow-y-auto border-l border-[#eee] bg-page p-3">
          {mode === "chat" || threadId === undefined ? (
            <SidePanel thread={thread} />
          ) : (
            <ClaimPanel session={session} threadId={threadId} mode={mode} claim={claim} returnsLoading={returns.isPending} />
          )}
        </aside>
      </div>
    </PageFrame>
  );
}

export type ThreadTab = "all" | "waiting" | "claim";

/** Marks the open thread read; a failed write re-syncs the unread counts instead of hiding the error. */
function useMarkRead(session: SellerSession, threadId: string | undefined) {
  const queryClient = useQueryClient();
  const { mutate } = useMutation({
    mutationFn: (id: string) => markChatRead(session, id),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["seller", "chat", "threads"] }),
  });
  useEffect(() => {
    if (threadId !== undefined) mutate(threadId);
  }, [threadId, mutate]);
}
