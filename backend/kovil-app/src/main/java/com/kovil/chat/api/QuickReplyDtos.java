package com.kovil.chat.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Saved seller reply templates (S-26). */
public final class QuickReplyDtos {

  public static final int MAX_BODY_LENGTH = 500;

  private QuickReplyDtos() {}

  public record QuickReplyView(UUID id, String body, Instant createdAt) {}

  public record CreateQuickReplyRequest(@NotBlank @Size(max = MAX_BODY_LENGTH) String body) {}
}
