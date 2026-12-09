package com.kovil.notice.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Wire DTOs for notices. Text limits mirror the V10211 check constraints. */
public final class NoticeDtos {

  public static final int MAX_TITLE = 200;
  public static final int MAX_BODY = 5000;

  private NoticeDtos() {}

  public record NewNotice(
      @NotNull NoticeAudience audience,
      @NotBlank @Size(max = MAX_TITLE) String title,
      @NotBlank @Size(max = MAX_BODY) String body) {}

  public record TranslationRequest(
      @NotBlank @Size(max = MAX_TITLE) String title, @NotBlank @Size(max = MAX_BODY) String body) {}

  /**
   * Preview text in English. {@code translated} is false when the vendor was down (original shown).
   */
  public record TranslationPreview(String title, String body, boolean translated) {}

  /** Admin list row: Korean original plus the stored English translation when there is one. */
  public record NoticeView(
      UUID id,
      NoticeAudience audience,
      String titleKo,
      String bodyKo,
      String titleEn,
      String bodyEn,
      Instant publishedAt) {}

  /** Public feed row, already in the reader's language. */
  public record NoticeItem(UUID id, String title, String body, Instant publishedAt) {}

  public record CreatedId(UUID id) {}
}
