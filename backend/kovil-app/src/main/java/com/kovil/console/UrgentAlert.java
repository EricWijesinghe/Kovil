package com.kovil.console;

import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;

/**
 * New urgent work since the last alert, and the staff push it becomes. The tap opens the queue with
 * the most pressing new work: overdue chats, then help-requested claims, then reported posts
 * (routes are on the Manager app's allow-list).
 */
record UrgentAlert(long delayedChats, long helpClaims, long reportedPosts) {

  static final String TITLE = "KOVIL 긴급 업무";

  boolean isEmpty() {
    return delayedChats <= 0 && helpClaims <= 0 && reportedPosts <= 0;
  }

  /** Empty when nothing new arrived. */
  Optional<UrgentAlert> nonEmpty() {
    return isEmpty() ? Optional.empty() : Optional.of(this);
  }

  String body() {
    StringJoiner parts = new StringJoiner(" · ");
    if (delayedChats > 0) {
      parts.add("응답 지연 채팅 " + delayedChats);
    }
    if (helpClaims > 0) {
      parts.add("도움 요청 클레임 " + helpClaims);
    }
    if (reportedPosts > 0) {
      parts.add("신고 게시물 " + reportedPosts);
    }
    return "새로 들어왔어요: " + parts;
  }

  Map<String, String> data() {
    String route;
    if (delayedChats > 0) {
      route = "/chats";
    } else if (helpClaims > 0) {
      route = "/claims";
    } else {
      route = "/reports";
    }
    return Map.of("route", route);
  }
}
