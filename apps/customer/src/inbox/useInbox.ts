import { useCallback, useEffect, useState } from "react";
import { listInbox, markAllInboxRead, markInboxRead } from "./inboxApi";
import { appendPage, markAllItemsRead, markItemRead, type InboxItem } from "./inboxModel";

export type InboxState =
  | { status: "loading" }
  | { status: "error" }
  | { status: "ready"; items: InboxItem[]; unreadCount: number; nextCursor: string | null; busy: boolean };

/** Paged inbox with optimistic read marks. A failed mark reloads the first page to resync. */
export function useInbox(token: string | undefined) {
  const [state, setState] = useState<InboxState>({ status: "loading" });

  const reload = useCallback(() => {
    if (!token) return;
    setState({ status: "loading" });
    listInbox(token)
      .then((page) => setState({ status: "ready", items: page.items, unreadCount: page.unreadCount, nextCursor: page.nextCursor, busy: false }))
      .catch(() => setState({ status: "error" }));
  }, [token]);

  useEffect(reload, [reload]);

  const loadMore = useCallback(() => {
    if (!token || state.status !== "ready" || !state.nextCursor || state.busy) return;
    const cursor = state.nextCursor;
    setState({ ...state, busy: true });
    listInbox(token, cursor)
      .then((page) =>
        setState((s) => (s.status === "ready" ? { ...s, items: appendPage(s.items, page.items), nextCursor: page.nextCursor, busy: false } : s)),
      )
      .catch(() => setState((s) => (s.status === "ready" ? { ...s, busy: false } : s)));
  }, [token, state]);

  const markRead = useCallback(
    (id: string) => {
      if (!token || state.status !== "ready") return;
      const target = state.items.find((i) => i.id === id);
      if (!target || target.read) return;
      setState({ ...state, items: markItemRead(state.items, id), unreadCount: Math.max(0, state.unreadCount - 1) });
      markInboxRead(token, id).catch(reload);
    },
    [token, state, reload],
  );

  const markAll = useCallback(() => {
    if (!token || state.status !== "ready") return;
    setState({ ...state, items: markAllItemsRead(state.items), unreadCount: 0 });
    markAllInboxRead(token).catch(reload);
  }, [token, state, reload]);

  return { state, reload, loadMore, markRead, markAll };
}
