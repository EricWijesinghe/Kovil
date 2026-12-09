/** True when any thread holds an unread message (drives the chat tab dot). */
export const hasUnreadThread = (threads: readonly { unreadCount: number }[]): boolean =>
  threads.some((t) => t.unreadCount > 0);
