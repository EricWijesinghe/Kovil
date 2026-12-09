package com.kovil.notice.api;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;

/** Wire shapes for notices. Audience is CONSUMER or SELLER. */
public final class NoticeDtos {

  public static final String CONSUMER = "CONSUMER";
  public static final String SELLER = "SELLER";
  static final String AUDIENCE_PATTERN = "^(CONSUMER|SELLER)$";

  private NoticeDtos() {}

  /** Query and path values are checked here: a bad audience is a 422, not a silent empty list. */
  public static String checkedAudience(String audience) {
    if (audience == null || !audience.matches(AUDIENCE_PATTERN)) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "Unknown audience");
    }
    return audience;
  }

  public record NoticeView(
      UUID id, String audience, String title, String body, boolean inApp, Instant publishedAt) {}

  /** Publishing is immediate in MVP: there is no draft state. */
  public record NewNotice(
      @NotNull @Pattern(regexp = AUDIENCE_PATTERN) String audience,
      @NotBlank @Size(max = 200) String title,
      @NotBlank @Size(max = 5000) String body,
      boolean inApp) {}

  public record TranslateRequest(
      @NotBlank @Size(max = 5000) String text, @NotBlank String locale) {}

  public record Translated(String text) {}

  public record CreatedId(UUID id) {}
}
