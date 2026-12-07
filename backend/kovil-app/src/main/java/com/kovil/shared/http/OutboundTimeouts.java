package com.kovil.shared.http;

import java.time.Duration;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;

/**
 * Shared timeout values for every outbound client. The guard test OutboundTimeoutsTest fails when a
 * client is built without one of these, so a new client cannot silently block a request thread.
 */
public final class OutboundTimeouts {

  /** Hand-built java.net.http requests. Connect timeouts are set on the HttpClient itself. */
  public static final Duration READ = Duration.ofSeconds(10);

  /** AWS SDK attempt timeout for small calls (SES, SQS). */
  public static final Duration SDK_ATTEMPT = Duration.ofSeconds(10);

  /** AWS SDK attempt timeout for object transfers, which can run longer. */
  public static final Duration SDK_TRANSFER_ATTEMPT = Duration.ofSeconds(60);

  private OutboundTimeouts() {}

  /** Overrides for an AWS SDK builder: each attempt and the whole call are bounded. */
  public static ClientOverrideConfiguration sdk(Duration attempt) {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(attempt)
        .apiCallTimeout(attempt.multipliedBy(3))
        .build();
  }
}
