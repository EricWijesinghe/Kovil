import { useEffect, useState } from "react";
import { listChatThreads } from "../api/sellerChat";
import { hasUnreadThread } from "./chatUnread";

export const CHAT_UNREAD_POLL_MS = 60_000;

/** Polls the buyer's threads once a minute; a failed poll keeps the last known state. */
export function useChatUnread(token: string | undefined): boolean {
  const [unread, setUnread] = useState(false);
  useEffect(() => {
    if (!token) {
      setUnread(false);
      return undefined;
    }
    let live = true;
    const poll = () => {
      listChatThreads(token)
        .then((threads) => live && setUnread(hasUnreadThread(threads)))
        .catch(() => undefined);
    };
    poll();
    const timer = setInterval(poll, CHAT_UNREAD_POLL_MS);
    return () => {
      live = false;
      clearInterval(timer);
    };
  }, [token]);
  return unread;
}
