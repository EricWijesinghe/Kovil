package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.benmanes.caffeine.cache.Ticker;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class PasskeyChallengesTest {

  @Test
  void challengeIsSpentOnce() {
    PasskeyChallenges challenges = new PasskeyChallenges(Ticker.systemTicker());
    PasskeyChallenges.Pending issued = challenges.issue(7L);

    assertThat(challenges.take(issued.id())).contains(issued);
    assertThat(challenges.take(issued.id())).isEmpty();
  }

  @Test
  void challengeExpiresAfterTtl() {
    AtomicLong nanos = new AtomicLong();
    PasskeyChallenges challenges = new PasskeyChallenges(nanos::get);
    PasskeyChallenges.Pending issued = challenges.issue(null);

    nanos.set(PasskeyChallenges.TTL.minusSeconds(1).toNanos());
    assertThat(challenges.take(issued.id())).isPresent();

    PasskeyChallenges.Pending late = challenges.issue(null);
    nanos.set(nanos.get() + PasskeyChallenges.TTL.plusSeconds(1).toNanos());
    assertThat(challenges.take(late.id())).isEmpty();
  }
}
