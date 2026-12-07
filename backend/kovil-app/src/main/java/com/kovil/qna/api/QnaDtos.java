package com.kovil.qna.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/**
 * Request and response shapes for product Q&A. Secret questions are masked for anonymous readers.
 */
public final class QnaDtos {

  private QnaDtos() {}

  public enum QuestionStatus {
    OPEN,
    ANSWERED,
    HIDDEN
  }

  public record AskRequest(@NotBlank @Size(max = 1000) String body, boolean secret) {}

  public record AnswerRequest(@NotBlank @Size(max = 2000) String body) {}

  public record VisibilityRequest(boolean hidden, @Size(max = 500) String note) {}

  /**
   * body and answer are null when a secret question is read by anyone but asker, seller or staff.
   */
  public record QuestionView(
      UUID id,
      UUID productId,
      String body,
      boolean secret,
      QuestionStatus status,
      String answer,
      Instant answeredAt,
      Instant createdAt) {}
}
