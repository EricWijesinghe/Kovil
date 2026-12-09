package com.kovil.auth.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * The Kakao id_token claims Kovil uses. The signature and issuer are checked by the decoder; this
 * checks the audience (our client id) and only trusts the email when Kakao marks it verified.
 */
record KakaoClaims(String subject, Optional<String> email, Optional<String> nickname) {

  static KakaoClaims of(Jwt jwt, String clientId) {
    List<String> audience = jwt.getAudience();
    String subject = jwt.getSubject();
    if (audience == null || !audience.contains(clientId) || subject == null || subject.isBlank()) {
      throw invalid();
    }
    Optional<String> email =
        Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))
            ? nonBlank(jwt.getClaimAsString("email"))
            : Optional.empty();
    return new KakaoClaims(subject, email, nonBlank(jwt.getClaimAsString("nickname")));
  }

  static ApiException invalid() {
    return new ApiException(
        HttpStatus.UNAUTHORIZED, ErrorCode.INVALID_CREDENTIALS, "Invalid Kakao token");
  }

  private static Optional<String> nonBlank(String value) {
    return Optional.ofNullable(value).filter(v -> !v.isBlank());
  }
}
