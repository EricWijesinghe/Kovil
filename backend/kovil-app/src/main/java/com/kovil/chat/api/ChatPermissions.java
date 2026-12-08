package com.kovil.chat.api;

/** Authority strings checked by @PreAuthorize; seeded in V1050. */
public final class ChatPermissions {

  public static final String READ = "chat:read";
  public static final String WRITE = "chat:write";

  private ChatPermissions() {}
}
