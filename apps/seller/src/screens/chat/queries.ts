import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { listChatMessages, listChatThreads, type ChatLang } from "../../chatApi";
import { listSellerReturns, type SellerReturn } from "../../returnsApi";
import type { SellerSession } from "../../session";

export const RETURNS_KEY = ["seller", "returns"] as const;

export function useChatThreads(session: SellerSession, lang: ChatLang) {
  return useQuery({
    queryKey: ["seller", "chat", "threads", lang],
    queryFn: () => listChatThreads(session, lang),
  });
}

export function useChatMessages(session: SellerSession, threadId: string | undefined, lang: ChatLang) {
  return useQuery({
    queryKey: ["seller", "chat", "messages", threadId, lang],
    queryFn: () => listChatMessages(session, threadId!, lang),
    enabled: threadId !== undefined,
  });
}

export function useSellerReturns(session: SellerSession) {
  return useQuery({ queryKey: RETURNS_KEY, queryFn: () => listSellerReturns(session) });
}

/** Runs one claim transition and refreshes the claim list, so every panel sees the new status. */
export function useClaimAction(run: () => Promise<SellerReturn>) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: run,
    onSettled: () => queryClient.invalidateQueries({ queryKey: RETURNS_KEY }),
  });
}
