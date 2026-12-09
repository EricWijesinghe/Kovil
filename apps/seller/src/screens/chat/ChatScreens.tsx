import { useParams } from "@tanstack/react-router";
import { useAuth } from "../../auth";
import { ChatPage, type ChatMode } from "./ChatPage";

/** Route entries: one workspace layout, the mode picks the claim step shown in the side panel. */
function ChatWorkspace({ mode }: { readonly mode: ChatMode }) {
  const { session } = useAuth();
  const { threadId } = useParams({ strict: false });
  if (session === null) return null;
  return <ChatPage session={session} threadId={threadId} mode={mode} />;
}

export function ChatScreen() {
  return <ChatWorkspace mode="chat" />;
}

export function ClaimScreen() {
  return <ChatWorkspace mode="claim" />;
}

export function ClaimRejectScreen() {
  return <ChatWorkspace mode="reject" />;
}

export function ClaimApproveScreen() {
  return <ChatWorkspace mode="approve" />;
}

export function ReturnConfirmScreen() {
  return <ChatWorkspace mode="confirm" />;
}
