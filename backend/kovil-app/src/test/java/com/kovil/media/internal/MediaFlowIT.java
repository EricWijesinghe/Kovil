package com.kovil.media.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.media.api.MediaDtos.MediaAssetView;
import com.kovil.media.api.MediaDtos.UploadRequest;
import com.kovil.media.api.MediaDtos.UploadTicket;
import com.kovil.media.api.MediaPurpose;
import com.kovil.media.api.OpenSellerApplicationQuery;
import com.kovil.media.internal.MalwareScanner.ScanVerdict;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.testing.PostgresIntegrationTest;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import javax.imageio.ImageIO;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Upload to READY through the real schema: ownership, purpose, moderation and URL strategy. */
class MediaFlowIT extends PostgresIntegrationTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
  private static final MediaProperties PROPS =
      new MediaProperties(
          "s3",
          "kovil-media-test",
          "ap-northeast-2",
          null,
          "https://media.test",
          Duration.ofMinutes(15),
          Duration.ofMinutes(5));
  private static final AtomicLong PHONE = new AtomicLong(System.nanoTime() % 100_000_000L);
  private static final String PNG = "image/png";
  private static final String PDF = "application/pdf";

  private static JdbcClient jdbc;

  /** Shared: the worker claims rows from every test, so all tests must see one store. */
  private static final InMemoryObjectStorage STORAGE = new InMemoryObjectStorage();

  private static final byte[] EICAR = "EICAR-TEST".getBytes(StandardCharsets.US_ASCII);

  @BeforeAll
  static void migrate() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    jdbc =
        JdbcClient.create(
            new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
  }

  @Test
  void sellerProductImageReachesReadyWithCdnUrls() throws IOException {
    Harness h = new Harness();
    long seller = user();
    UUID id = uploadAndComplete(h, seller, MediaPurpose.PRODUCT, pngBytes(2000, 1000));
    drain(h);

    MediaAssetView view = h.service.get(seller, id);
    assertThat(view.status()).isEqualTo("READY");
    assertThat(view.moderationStatus()).isEqualTo("APPROVED");
    assertThat(view.urls().get("large"))
        .isEqualTo("https://media.test/product/" + id + "/large.webp");
    assertThat(h.service.publicViews(List.of(id))).hasSize(1);
    assertThat(STORAGE.objects).doesNotContainKey("quarantine/product/" + id);
  }

  @Test
  void privateReturnPhotoGetsSignedUrlAndNoCdnView() throws IOException {
    Harness h = new Harness();
    long buyer = user();
    UUID id = uploadAndComplete(h, buyer, MediaPurpose.RETURN, pngBytes(400, 300));
    drain(h);

    MediaAssetView view = h.service.get(buyer, id);
    assertThat(view.urls()).containsOnlyKeys("large");
    assertThat(view.urls().get("large")).startsWith("https://fake.test/get/return/" + id);
    assertThat(view.urlsExpireAt()).isNotNull();
    assertThat(h.service.publicViews(List.of(id))).isEmpty();
  }

  @Test
  void foreignOwnerGetsNotFound() throws IOException {
    Harness h = new Harness();
    UUID id = uploadAndComplete(h, user(), MediaPurpose.REVIEW, pngBytes(100, 100));
    drain(h);
    assertThatCodeIs(() -> h.service.get(user(), id), ErrorCode.NOT_FOUND);
  }

  @Test
  void requireReadyOwnedRejectsWrongPurposeAndDuplicates() throws IOException {
    Harness h = new Harness();
    long owner = user();
    UUID id = uploadAndComplete(h, owner, MediaPurpose.REVIEW, pngBytes(100, 100));
    drain(h);
    h.service.requireReadyOwned(owner, MediaPurpose.REVIEW, List.of(id));
    assertThatCodeIs(
        () -> h.service.requireReadyOwned(owner, MediaPurpose.RETURN, List.of(id)),
        ErrorCode.VALIDATION_FAILED);
    assertThatCodeIs(
        () -> h.service.requireReadyOwned(owner, MediaPurpose.REVIEW, List.of(id, id)),
        ErrorCode.VALIDATION_FAILED);
  }

  @Test
  void infectedUploadIsRejectedAndOriginalRemoved() throws IOException {
    Harness h = new Harness();
    long owner = user();
    UUID id = uploadAndComplete(h, owner, MediaPurpose.SUPPORT, infectedPng());
    drain(h);
    assertThat(h.service.get(owner, id).status()).isEqualTo("REJECTED");
    assertThat(STORAGE.objects).doesNotContainKey("quarantine/support/" + id);
  }

  @Test
  void declaredTypeMustMatchSniffedBytes() throws IOException {
    Harness h = new Harness();
    long owner = user();
    UploadTicket ticket =
        h.service.createUpload(
            actor(owner, Role.CUSTOMER),
            new UploadRequest(MediaPurpose.REVIEW, "image/jpeg", pngBytes(50, 50).length));
    STORAGE.write("quarantine/review/" + ticket.id(), pngBytes(50, 50), "image/jpeg");
    h.service.complete(owner, ticket.id());
    drain(h);
    assertThat(h.service.get(owner, ticket.id()).status()).isEqualTo("REJECTED");
  }

  @Test
  void sellerDocRefusedForCustomerWithoutApplication() {
    Harness h = new Harness();
    assertSellerDocForbidden(h, user());
  }

  @Test
  void sellerDocRefusedForCustomerWithClosedApplication() {
    Harness h = new Harness();
    for (String status : List.of("APPROVED", "REJECTED")) {
      long applicant = user();
      application(applicant, status);
      assertSellerDocForbidden(h, applicant);
    }
  }

  @Test
  void sellerDocAllowedForCustomerWithOpenApplication() {
    Harness h = new Harness();
    for (String status : List.of("REQUESTED", "VERIFYING")) {
      long applicant = user();
      application(applicant, status);
      UploadTicket ticket = sellerDocTicket(h, applicant);
      assertThat(ticket.id()).isNotNull();
    }
  }

  @Test
  void sellerDocRefusedWhenOnlyAnotherUsersApplicationIsOpen() {
    Harness h = new Harness();
    application(user(), "REQUESTED");
    assertSellerDocForbidden(h, user());
  }

  @Test
  void applicantPdfIsStoredPrivateAndServedBySignedUrl() {
    Harness h = new Harness();
    long applicant = user();
    application(applicant, "REQUESTED");
    byte[] pdf = "%PDF-1.7\n%test document\n".getBytes(StandardCharsets.US_ASCII);
    UUID id = uploadDocument(h, applicant, PDF, pdf);
    drain(h);

    MediaAssetView view = h.service.get(applicant, id);
    assertThat(view.status()).isEqualTo("READY");
    assertThat(view.urls().get("large"))
        .startsWith("https://fake.test/get/seller-doc/" + id + "/document.pdf");
    assertThat(h.service.publicViews(List.of(id))).isEmpty();
    assertThat(STORAGE.objects).containsKey("seller-doc/" + id + "/document.pdf");
    assertThat(STORAGE.objects).doesNotContainKey("quarantine/seller-doc/" + id);
  }

  @Test
  void applicantPdfWithoutPdfHeaderIsRejected() {
    Harness h = new Harness();
    long applicant = user();
    application(applicant, "REQUESTED");
    byte[] html = "<html><script>x</script></html>".getBytes(StandardCharsets.US_ASCII);
    UUID id = uploadDocument(h, applicant, PDF, html);
    drain(h);

    assertThat(h.service.get(applicant, id).status()).isEqualTo("REJECTED");
    assertThat(STORAGE.objects).doesNotContainKey("seller-doc/" + id + "/document.pdf");
    assertThat(STORAGE.objects).doesNotContainKey("quarantine/seller-doc/" + id);
  }

  private static void assertSellerDocForbidden(Harness h, long userId) {
    assertThatThrownBy(() -> sellerDocTicket(h, userId))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> {
              assertThat(e.status()).isEqualTo(HttpStatus.FORBIDDEN);
              assertThat(e.code()).isEqualTo(ErrorCode.AUTH_FORBIDDEN);
            });
  }

  private static UploadTicket sellerDocTicket(Harness h, long userId) {
    return h.service.createUpload(
        actor(userId, Role.CUSTOMER), new UploadRequest(MediaPurpose.SELLER_DOC, PDF, 1024));
  }

  private static UUID uploadDocument(Harness h, long owner, String contentType, byte[] bytes) {
    UploadTicket ticket =
        h.service.createUpload(
            actor(owner, Role.CUSTOMER),
            new UploadRequest(MediaPurpose.SELLER_DOC, contentType, bytes.length));
    STORAGE.write(MediaPolicy.stagingKey(MediaPurpose.SELLER_DOC, ticket.id()), bytes, contentType);
    h.service.complete(owner, ticket.id());
    return ticket.id();
  }

  /** Inserts a seller application row in the given status for a user. */
  private static void application(long userId, String status) {
    jdbc.sql(
            """
            INSERT INTO seller_application (user_id, status, display_name, business_type,
              reg_no_enc, reg_no_bidx, representative_enc, contact_enc, road_enc, postal_enc)
            VALUES (:u, :s, 'Test Shop', 'INDIVIDUAL', decode('00', 'hex'), :bidx,
              decode('00', 'hex'), decode('00', 'hex'), decode('00', 'hex'), decode('00', 'hex'))
            """)
        .param("u", userId)
        .param("s", status)
        .param("bidx", "bidx-" + userId + "-" + status)
        .update();
  }

  /** Open-application lookup backed by the real seller_application rows. */
  private static final OpenSellerApplicationQuery DB_OPEN_APPLICATIONS =
      userId ->
          jdbc.sql(
                      "SELECT count(*) FROM seller_application WHERE user_id = :u"
                          + " AND status IN ('REQUESTED','VERIFYING')")
                  .param("u", userId)
                  .query(Long.class)
                  .single()
              > 0;

  private static UUID uploadAndComplete(Harness h, long owner, MediaPurpose purpose, byte[] png) {
    Role role = purpose == MediaPurpose.PRODUCT ? Role.SELLER : Role.CUSTOMER;
    UploadTicket ticket =
        h.service.createUpload(actor(owner, role), new UploadRequest(purpose, PNG, png.length));
    STORAGE.write(MediaPolicy.stagingKey(purpose, ticket.id()), png, PNG);
    h.service.complete(owner, ticket.id());
    return ticket.id();
  }

  private static long user() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:phone) RETURNING id")
        .param("phone", "+8210" + PHONE.incrementAndGet())
        .query(Long.class)
        .single();
  }

  private static Actor actor(long id, Role role) {
    return new Actor(id, EnumSet.of(role));
  }

  private static byte[] pngBytes(int width, int height) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "png", out);
    return out.toByteArray();
  }

  /** Bytes after the PNG end marker: still decodable, and the scan hook flags them. */
  private static byte[] infectedPng() throws IOException {
    byte[] png = pngBytes(100, 100);
    byte[] out = Arrays.copyOf(png, png.length + EICAR.length);
    System.arraycopy(EICAR, 0, out, png.length, EICAR.length);
    return out;
  }

  private static void drain(Harness h) {
    while (h.processor.processBatch() > 0) {
      // worker claims in batches of 10; keep going until the shared queue is empty
    }
  }

  private static void assertThatCodeIs(Runnable call, String code) {
    assertThatThrownBy(call::run)
        .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo(code));
  }

  /** Wires the real service, repository and worker. Default scanner flags the EICAR marker. */
  private static final class Harness {
    final MediaService service;
    final MediaProcessor processor;

    Harness() {
      MediaRepository repo = new MediaRepository(jdbc);
      MediaViews views =
          new MediaViews(
              STORAGE, PROPS, CLOCK, new com.kovil.integration.FakeIntegrationCredentials());
      this.service =
          new MediaService(
              repo, STORAGE, PROPS, (key, rule) -> {}, CLOCK, views, DB_OPEN_APPLICATIONS);
      MalwareScanner scanner =
          content -> indexOf(content, EICAR) >= 0 ? ScanVerdict.INFECTED : ScanVerdict.CLEAN;
      this.processor = new MediaProcessor(repo, STORAGE, scanner, new ImageTranscoder(), CLOCK);
    }

    private static int indexOf(byte[] haystack, byte[] needle) {
      for (int i = 0; i + needle.length <= haystack.length; i++) {
        if (Arrays.equals(haystack, i, i + needle.length, needle, 0, needle.length)) {
          return i;
        }
      }
      return -1;
    }
  }
}
