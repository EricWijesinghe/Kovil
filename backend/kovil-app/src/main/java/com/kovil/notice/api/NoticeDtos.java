package com.kovil.notice.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/**
 * Staff notice payloads. Consumer notices carry an English translation; seller notices stay in
 * Korean.
 */
public final class NoticeDtos {

  private NoticeDtos() {}

  /** Audience is CONSUMER or SELLER. Title and body are Korean, the source language. */
  public record NoticeRequest(
      @NotBlank String audience,
      @NotBlank @Size(max = 120) String titleKo,
      @NotBlank @Size(max = 2000) String bodyKo) {}

  public record NoticeView(
      UUID id,
      String audience,
      String titleKo,
      String bodyKo,
      String titleEn,
      String bodyEn,
      Instant createdAt) {}
}
