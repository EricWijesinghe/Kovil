package com.kovil.notify.internal;

import com.kovil.notify.api.WebPushDtos.Subscribe;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registers and revokes the caller's web push subscriptions and exposes the VAPID public key. */
@Service
public class WebPushService {

  private final WebPushSubscriptionRepository subscriptions;
  private final WebPushSender sender;

  WebPushService(WebPushSubscriptionRepository subscriptions, WebPushSender sender) {
    this.subscriptions = subscriptions;
    this.sender = sender;
  }

  public Optional<String> publicKey() {
    return sender.applicationServerKey();
  }

  @Transactional
  public long subscribe(long userId, Subscribe body) {
    if (!WebPushSender.allowedEndpoint(body.endpoint())) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "unsupported push service");
    }
    return subscriptions
        .upsert(userId, body.endpoint(), body.keys().p256dh(), body.keys().auth(), body.locale())
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.CONFLICT,
                    ErrorCode.VALIDATION_FAILED,
                    "push subscription belongs to another account"));
  }

  @Transactional
  public void revoke(long userId, long id) {
    subscriptions.revoke(userId, id);
  }
}
