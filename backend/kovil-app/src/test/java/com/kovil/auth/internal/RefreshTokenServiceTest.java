package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RefreshTokenServiceTest {

  private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");
  private static final long USER = 42L;

  private final FakeStore store = new FakeStore();
  private final LoginEvents events = mock(LoginEvents.class);
  private final MutableClock clock = new MutableClock(START);
  private final RefreshTokenService service =
      new RefreshTokenService(store, events, TestFixtures.authProperties(), clock);

  @Test
  void rotationIssuesNewTokenAndRetiresOldOne() {
    UUID family = UUID.randomUUID();
    String first = service.issue(USER, family, Audience.CUSTOMER, TestFixtures.INFO);

    RefreshTokenService.Rotated rotated = service.rotate(first, TestFixtures.INFO);

    assertThat(rotated.nextToken()).isNotEqualTo(first);
    assertThat(rotated.family()).isEqualTo(family);
    assertThat(rotated.userId()).isEqualTo(USER);
    assertThat(service.rotate(rotated.nextToken(), TestFixtures.INFO).family()).isEqualTo(family);
  }

  @Test
  void storesOnlyHashOfToken() {
    String raw = service.issue(USER, UUID.randomUUID(), Audience.CUSTOMER, TestFixtures.INFO);

    assertThat(store.rows.get(0).hash).isEqualTo(RefreshTokenService.hash(raw));
    assertThat(store.rows.get(0).hash).isNotEqualTo(raw);
  }

  @Test
  void reuseOfRotatedTokenRevokesWholeFamily() {
    UUID family = UUID.randomUUID();
    String first = service.issue(USER, family, Audience.CUSTOMER, TestFixtures.INFO);
    String second = service.rotate(first, TestFixtures.INFO).nextToken();

    assertThatThrownBy(() -> service.rotate(first, TestFixtures.INFO))
        .isInstanceOf(ApiException.class)
        .extracting(e -> ((ApiException) e).code())
        .isEqualTo(ErrorCode.REFRESH_INVALID);
    assertThatThrownBy(() -> service.rotate(second, TestFixtures.INFO))
        .isInstanceOf(ApiException.class);
    verify(events)
        .record(
            eq(USER),
            eq(LoginEvents.Method.REFRESH),
            eq(LoginEvents.Outcome.REUSE_DETECTED),
            any());
  }

  @Test
  void logoutRevokesFamily() {
    UUID family = UUID.randomUUID();
    String raw = service.issue(USER, family, Audience.STAFF, TestFixtures.INFO);

    service.revokeFamily(family);

    assertThatThrownBy(() -> service.rotate(raw, TestFixtures.INFO))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void expiredTokenIsRejected() {
    String raw = service.issue(USER, UUID.randomUUID(), Audience.CUSTOMER, TestFixtures.INFO);
    clock.advance(Duration.ofDays(31));

    assertThatThrownBy(() -> service.rotate(raw, TestFixtures.INFO))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void losingTheRotationRaceRevokesFamily() {
    UUID family = UUID.randomUUID();
    String raw = service.issue(USER, family, Audience.CUSTOMER, TestFixtures.INFO);
    store.failNextMarkUsed = true;

    assertThatThrownBy(() -> service.rotate(raw, TestFixtures.INFO))
        .isInstanceOf(ApiException.class);
    assertThat(store.rows.get(0).revoked).isTrue();
  }

  @Test
  void unknownTokenIsRejected() {
    assertThatThrownBy(() -> service.rotate("not-a-token", TestFixtures.INFO))
        .isInstanceOf(ApiException.class);
  }

  /** In-memory stand-in for the JDBC store; mirrors the SQL guards on markUsed. */
  static final class FakeStore implements RefreshTokenStore {

    static final class Row {
      long id;
      long userId;
      UUID family;
      Audience audience;
      boolean revoked;
      Instant usedAt;
      Instant expiresAt;
      String hash;
    }

    final List<Row> rows = new ArrayList<>();
    boolean failNextMarkUsed;

    @Override
    public void insert(NewToken token, Instant createdAt) {
      Row row = new Row();
      row.id = rows.size() + 1L;
      row.userId = token.userId();
      row.family = token.family();
      row.audience = token.audience();
      row.expiresAt = token.expiresAt();
      row.hash = token.hash();
      rows.add(row);
    }

    @Override
    public Optional<StoredToken> findByHash(String hash) {
      return rows.stream()
          .filter(r -> r.hash.equals(hash))
          .findFirst()
          .map(
              r ->
                  new StoredToken(
                      r.id,
                      r.userId,
                      r.family,
                      r.audience,
                      r.revoked,
                      r.usedAt != null,
                      r.expiresAt));
    }

    @Override
    public boolean markUsed(long id, Instant usedAt) {
      if (failNextMarkUsed) {
        failNextMarkUsed = false;
        return false;
      }
      for (Row r : rows) {
        if (r.id == id && !r.revoked && r.usedAt == null) {
          r.revoked = true;
          r.usedAt = usedAt;
          return true;
        }
      }
      return false;
    }

    @Override
    public void revokeFamily(UUID family) {
      rows.stream().filter(r -> r.family.equals(family)).forEach(r -> r.revoked = true);
    }

    @Override
    public void revokeAllForUser(long userId) {
      rows.stream().filter(r -> r.userId == userId).forEach(r -> r.revoked = true);
    }
  }
}
