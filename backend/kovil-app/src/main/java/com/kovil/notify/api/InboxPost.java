package com.kovil.notify.api;

/**
 * One in-app message. {@code deepLink} is an in-app path such as {@code /orders/...}, never a URL.
 */
public record InboxPost(
    long userId,
    InboxKind kind,
    String title,
    String body,
    String deepLink,
    String imageUrl,
    Integer discountPercent) {

  public InboxPost(long userId, InboxKind kind, String title, String body, String deepLink) {
    this(userId, kind, title, body, deepLink, null, null);
  }

  public InboxPost {
    if (title == null || title.isBlank() || title.length() > 200) {
      throw new IllegalArgumentException("inbox title must be 1-200 chars");
    }
    if (body != null && body.length() > 1000) {
      throw new IllegalArgumentException("inbox body must be at most 1000 chars");
    }
    if (deepLink != null && (!deepLink.startsWith("/") || deepLink.startsWith("//"))) {
      throw new IllegalArgumentException("deep link must be an in-app path");
    }
    if (imageUrl != null && !imageUrl.startsWith("https://")) {
      throw new IllegalArgumentException("inbox image must be https");
    }
    if (discountPercent != null && (discountPercent < 1 || discountPercent > 99)) {
      throw new IllegalArgumentException("discount percent must be 1-99");
    }
  }
}
