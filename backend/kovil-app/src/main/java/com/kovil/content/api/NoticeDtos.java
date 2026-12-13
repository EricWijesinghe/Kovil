package com.kovil.content.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Admin notice contract. Audience is CONSUMER or SELLER. */
public final class NoticeDtos {

  private NoticeDtos() {}

  public record NoticeRequest(
      @NotBlank @Pattern(regexp = "CONSUMER|SELLER") String audience,
      @NotBlank @Size(max = 200) String title,
      @NotBlank @Size(max = 5000) String body,
      boolean inboxCopy) {}

  public record NoticeView(
      UUID id, String audience, String title, boolean inboxCopy, Instant createdAt) {}

  /** Customer app view: the published Korean text, newest first. */
  public record CustomerNotice(UUID id, String title, String body, Instant createdAt) {}

  public record TranslationRequest(
      @NotBlank @Size(max = 5000) String text, @NotBlank String locale) {}

  /** {@code fallback} is true when the provider was unavailable and the Korean text came back. */
  public record TranslationPreview(String text, boolean fallback) {}
}
