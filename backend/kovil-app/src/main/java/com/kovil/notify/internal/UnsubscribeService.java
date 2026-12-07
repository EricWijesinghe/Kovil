package com.kovil.notify.internal;

import com.kovil.shared.error.ProblemException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Withdraws marketing consent from a signed link (RFC 8058 one-click or footer link). */
@Service
public class UnsubscribeService {

  static final String CONSENT_VERSION = "unsubscribe-link-v1";
  static final String CHANNEL = "EMAIL";

  private final UnsubscribeTokens tokens;
  private final ConsentRegistry consents;

  UnsubscribeService(UnsubscribeTokens tokens, ConsentRegistry consents) {
    this.tokens = tokens;
    this.consents = consents;
  }

  @Transactional
  public void oneClick(String token) {
    long userId =
        tokens
            .verify(token)
            .orElseThrow(
                () ->
                    new ProblemException(
                        HttpStatus.BAD_REQUEST,
                        "UNSUBSCRIBE_TOKEN_INVALID",
                        "unsubscribe link is invalid"));
    consents.setMarketing(userId, false, CONSENT_VERSION, CHANNEL);
  }
}
