import { useEffect, useState } from "react";
import { getUnreadCount } from "./inboxApi";

export const UNREAD_POLL_MS = 60_000;

/** Bell badge source. Polls once a minute; a failed poll keeps the last known count. */
export function useUnreadCount(token: string | undefined): number {
  const [count, setCount] = useState(0);
  useEffect(() => {
    if (!token) {
      setCount(0);
      return undefined;
    }
    let live = true;
    const poll = () => {
      getUnreadCount(token)
        .then((res) => live && setCount(res.count))
        .catch(() => undefined);
    };
    poll();
    const timer = setInterval(poll, UNREAD_POLL_MS);
    return () => {
      live = false;
      clearInterval(timer);
    };
  }, [token]);
  return count;
}
