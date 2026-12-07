package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.auth.api.OtpChannel;
import com.kovil.shared.crypto.BlindIndex;
import com.kovil.shared.ratelimit.RateLimitExceededException;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class OtpServiceTest {

  private static final String EMAIL = "buyer@example.com";
  private static final String WRONG = "000000";

  private final MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
  private final FakeOtpStore store = new FakeOtpStore();
  private final List<String> sent = new ArrayList<>();
  private final List<String> consumed = new ArrayList<>();
  private final DeviceIds devices = new DeviceIds(TestFixtures.blindIndex());
  private final String device = devices.issue();
  private final ClientInfo known = new ClientInfo("203.0.113.7", device, "junit", "ko-KR");
  private final OtpService otp = newService();

  private OtpService newService() {
    BlindIndex blind = TestFixtures.blindIndex();
    return new OtpService(
        store,
        devices,
        (channel, destination, code) -> sent.add(code),
        blind,
        (key, rule) -> consumed.add(rule.name() + '|' + key),
        new OtpSendBackoff(),
        TestFixtures.authProperties(),
        clock);
  }

  /** Advances past the longest backoff so each helper call is a fresh, allowed send. */
  private String sendAndGetCode() {
    clock.advance(OtpSendBackoff.MAX);
    otp.send(OtpChannel.EMAIL, EMAIL, known);
    return sent.get(sent.size() - 1);
  }

  @Test
  void sendConsumesIpDeviceAndDestinationBuckets() {
    sendAndGetCode();

    assertThat(consumed)
        .containsExactly(
            "auth.otpSendIp|203.0.113.7",
            "auth.otpSendDevice|" + devices.verify(device).orElseThrow(),
            "auth.otpSend|" + bidx(EMAIL));
  }

  @Test
  void missingDeviceIdUsesStricterUnverifiedBucketAndIssuesOne() {
    ClientInfo noDevice = new ClientInfo("203.0.113.7", null, "junit", "ko-KR");

    String issued = otp.send(OtpChannel.EMAIL, EMAIL, noDevice);

    assertThat(consumed)
        .containsExactly(
            "auth.otpSendIp|203.0.113.7",
            "auth.otpSendUnverifiedDevice|unverified:203.0.113.7",
            "auth.otpSend|" + bidx(EMAIL));
    assertThat(devices.verify(issued)).isPresent();
  }

  @Test
  void forgedDeviceIdGetsNoPerDeviceCapAndRotatingItBuysNothing() {
    ClientInfo forged = new ClientInfo("203.0.113.7", "device-1", "junit", "ko-KR");

    otp.send(OtpChannel.EMAIL, EMAIL, forged);

    assertThat(consumed)
        .noneMatch(entry -> entry.startsWith("auth.otpSendDevice|"))
        .contains("auth.otpSendUnverifiedDevice|unverified:203.0.113.7");
  }

  @Test
  void verifiedDeviceIsEchoedBackUnchanged() {
    assertThat(otp.send(OtpChannel.EMAIL, EMAIL, known)).isEqualTo(device);
  }

  @Test
  void secondSendInsideBackoffIsRejectedAndStoresNoCode() {
    otp.send(OtpChannel.EMAIL, EMAIL, TestFixtures.INFO);

    assertThatThrownBy(() -> otp.send(OtpChannel.EMAIL, EMAIL, TestFixtures.INFO))
        .isInstanceOf(RateLimitExceededException.class)
        .satisfies(
            e ->
                assertThat(((RateLimitExceededException) e).retryAfterSeconds())
                    .isEqualTo(OtpSendBackoff.BASE.toSeconds()));
    assertThat(store.rows).hasSize(1);
  }

  @Test
  void sendAllowedOnceBackoffWindowHasPassed() {
    otp.send(OtpChannel.EMAIL, EMAIL, TestFixtures.INFO);
    clock.advance(OtpSendBackoff.BASE);

    otp.send(OtpChannel.EMAIL, EMAIL, TestFixtures.INFO);

    assertThat(store.rows).hasSize(2);
  }

  private static String bidx(String destination) {
    return TestFixtures.blindIndex().of("email", destination);
  }

  @Test
  void correctCodeVerifiesOnlyOnce() {
    String code = sendAndGetCode();

    otp.verify(OtpChannel.EMAIL, EMAIL, code);

    assertCode(
        () -> otp.verify(OtpChannel.EMAIL, EMAIL, code),
        ErrorCode.OTP_INVALID,
        HttpStatus.UNAUTHORIZED);
  }

  @Test
  void fiveWrongAttemptsAreInvalidAndSixthIsLockedEvenWhenCorrect() {
    String code = sendAndGetCode();
    String wrong = code.equals(WRONG) ? "000001" : WRONG;

    for (int i = 0; i < 5; i++) {
      assertCode(
          () -> otp.verify(OtpChannel.EMAIL, EMAIL, wrong),
          ErrorCode.OTP_INVALID,
          HttpStatus.UNAUTHORIZED);
    }
    assertCode(
        () -> otp.verify(OtpChannel.EMAIL, EMAIL, code),
        ErrorCode.OTP_LOCKED,
        HttpStatus.TOO_MANY_REQUESTS);
  }

  @Test
  void correctCodeOnFifthAttemptStillWorks() {
    String code = sendAndGetCode();
    String wrong = code.equals(WRONG) ? "000001" : WRONG;
    for (int i = 0; i < 4; i++) {
      assertCode(
          () -> otp.verify(OtpChannel.EMAIL, EMAIL, wrong),
          ErrorCode.OTP_INVALID,
          HttpStatus.UNAUTHORIZED);
    }

    otp.verify(OtpChannel.EMAIL, EMAIL, code);
  }

  @Test
  void expiredCodeIsRejectedAtFiveMinutes() {
    String code = sendAndGetCode();
    clock.advance(Duration.ofMinutes(5));

    assertCode(
        () -> otp.verify(OtpChannel.EMAIL, EMAIL, code),
        ErrorCode.OTP_INVALID,
        HttpStatus.UNAUTHORIZED);
  }

  @Test
  void resendInvalidatesPreviousCode() {
    String first = sendAndGetCode();
    String second = sendAndGetCode();

    if (!first.equals(second)) {
      assertCode(
          () -> otp.verify(OtpChannel.EMAIL, EMAIL, first),
          ErrorCode.OTP_INVALID,
          HttpStatus.UNAUTHORIZED);
    }
    otp.verify(OtpChannel.EMAIL, EMAIL, second);
  }

  @Test
  void storedValueIsHmacNotPlaintext() {
    String code = sendAndGetCode();

    FakeOtpStore.Row row = store.rows.get(0);
    assertThat(row.hash).hasSize(64).isNotEqualTo(code).doesNotContain(code);
  }

  @Test
  void codeIsSixDigits() {
    String code = sendAndGetCode();

    assertThat(code).matches("[0-9]{6}");
  }

  @Test
  void localSenderMasksDestination() {
    assertThat(LocalOtpSender.mask("+821012345678")).isEqualTo("*********5678");
    assertThat(LocalOtpSender.mask("ab")).isEqualTo("****");
  }

  private static void assertCode(Runnable action, String code, HttpStatus status) {
    assertThatThrownBy(action::run)
        .isInstanceOf(ApiException.class)
        .satisfies(
            e -> {
              assertThat(((ApiException) e).code()).isEqualTo(code);
              assertThat(((ApiException) e).status()).isEqualTo(status);
            });
  }

  /** In-memory OTP table with the same attempt and liveness rules as JdbcOtpStore. */
  static final class FakeOtpStore implements OtpStore {

    static final class Row {
      long id;
      String bidx;
      String hash;
      Instant createdAt;
      Instant expiresAt;
      int attempts;
      boolean consumed;
    }

    final List<Row> rows = new ArrayList<>();

    @Override
    public void invalidateActive(String targetBidx) {
      rows.stream().filter(r -> r.bidx.equals(targetBidx)).forEach(r -> r.consumed = true);
    }

    @Override
    public void insert(
        OtpChannel channel,
        String targetBidx,
        String codeHash,
        String ip,
        Instant now,
        Instant expiresAt) {
      Row row = new Row();
      row.id = rows.size() + 1L;
      row.bidx = targetBidx;
      row.hash = codeHash;
      row.createdAt = now;
      row.expiresAt = expiresAt;
      rows.add(row);
    }

    @Override
    public Optional<Attempt> claimAttempt(String targetBidx, Instant now, int maxAttempts) {
      Optional<Row> newest = live(targetBidx, now).reduce((a, b) -> b);
      if (newest.isEmpty() || newest.get().attempts >= maxAttempts) {
        return Optional.empty();
      }
      newest.get().attempts++;
      return Optional.of(new Attempt(newest.get().id, newest.get().hash));
    }

    @Override
    public boolean hasActive(String targetBidx, Instant now) {
      return live(targetBidx, now).findAny().isPresent();
    }

    @Override
    public boolean consume(long id) {
      for (Row r : rows) {
        if (r.id == id && !r.consumed) {
          r.consumed = true;
          return true;
        }
      }
      return false;
    }

    private java.util.stream.Stream<Row> live(String targetBidx, Instant now) {
      return rows.stream()
          .filter(r -> r.bidx.equals(targetBidx) && !r.consumed && r.expiresAt.isAfter(now));
    }
  }
}
