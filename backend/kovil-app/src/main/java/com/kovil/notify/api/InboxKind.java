package com.kovil.notify.api;

/** Inbox item families. The category decides whether marketing consent gates the item. */
public enum InboxKind {
  ORDER(NotifyCategory.SERVICE),
  QNA_ANSWER(NotifyCategory.SERVICE),
  DEAL(NotifyCategory.MARKETING),
  FOLLOWED_SHOP(NotifyCategory.MARKETING),
  CHAT(NotifyCategory.SERVICE),
  COMMUNITY_COMMENT(NotifyCategory.SERVICE),
  POINTS_EARNED(NotifyCategory.SERVICE),
  POINTS_EXPIRING(NotifyCategory.SERVICE),
  REFUND(NotifyCategory.SERVICE);

  private final NotifyCategory category;

  InboxKind(NotifyCategory category) {
    this.category = category;
  }

  public NotifyCategory category() {
    return category;
  }
}
