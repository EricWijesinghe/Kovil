package com.kovil.media.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.media.api.MediaDtos.UploadRequest;
import com.kovil.media.api.MediaPurpose;
import com.kovil.media.internal.MediaPolicy.Kind;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class MediaPolicyTest {

  private static final Actor CUSTOMER = new Actor(1L, EnumSet.of(Role.CUSTOMER));
  private static final Actor SELLER = new Actor(2L, EnumSet.of(Role.SELLER));
  private static final Actor STAFF_ACTOR = new Actor(3L, EnumSet.of(Role.STAFF));
  private static final UUID ID = UUID.fromString("0190a000-0000-7000-8000-000000000001");
  private static final BooleanSupplier OPEN = () -> true;
  private static final BooleanSupplier CLOSED = () -> false;
  private static final String PNG_HEAD = "\u0089PNG\r\n\u001a\n0000";

  @Test
  void sniffsRealFormatFromMagicBytes() {
    byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0, 0, 0, 0, 0, 0, 0, 0, 0};
    byte[] png = bytes("\u0089PNG\r\n\u001a\n0000");
    byte[] webp = bytes("RIFF0000WEBPVP8 ");
    assertThat(MediaPolicy.sniff(jpeg)).contains(Kind.JPEG);
    assertThat(MediaPolicy.sniff(png)).contains(Kind.PNG);
    assertThat(MediaPolicy.sniff(webp)).contains(Kind.WEBP);
  }

  @Test
  void rejectsUnknownOrTruncatedContent() {
    assertThat(MediaPolicy.sniff(bytes("<html><script>x</script>"))).isEmpty();
    assertThat(MediaPolicy.sniff(bytes("RIFF0000AVI 0000"))).isEmpty();
    assertThat(MediaPolicy.sniff(bytes("GIF89a"))).isEmpty();
  }

  @Test
  void customerCannotUploadProductImages() {
    UploadRequest request = new UploadRequest(MediaPurpose.PRODUCT, "image/jpeg", 1024);
    assertForbidden(() -> MediaPolicy.requireUpload(CUSTOMER, request, OPEN));
  }

  @Test
  void customerWithoutOpenApplicationCannotUploadSellerDocs() {
    UploadRequest doc = new UploadRequest(MediaPurpose.SELLER_DOC, "application/pdf", 1024);
    assertForbidden(() -> MediaPolicy.requireUpload(CUSTOMER, doc, CLOSED));
  }

  @Test
  void customerWithOpenApplicationCanUploadSellerDocs() {
    UploadRequest doc = new UploadRequest(MediaPurpose.SELLER_DOC, "application/pdf", 1024);
    assertThatCode(() -> MediaPolicy.requireUpload(CUSTOMER, doc, OPEN)).doesNotThrowAnyException();
  }

  @Test
  void customerWithOpenApplicationStillRefusedForProductAndAllowedReview() {
    UploadRequest product = new UploadRequest(MediaPurpose.PRODUCT, "image/jpeg", 1024);
    UploadRequest review = new UploadRequest(MediaPurpose.REVIEW, "image/jpeg", 1024);
    assertForbidden(() -> MediaPolicy.requireUpload(CUSTOMER, product, OPEN));
    assertThatCode(() -> MediaPolicy.requireUpload(CUSTOMER, review, OPEN))
        .doesNotThrowAnyException();
  }

  @Test
  void openApplicationIsOnlyConsultedForSellerDocs() {
    UploadRequest product = new UploadRequest(MediaPurpose.PRODUCT, "image/jpeg", 1024);
    AtomicBoolean asked = new AtomicBoolean(false);
    BooleanSupplier spy =
        () -> {
          asked.set(true);
          return false;
        };
    assertThatCode(() -> MediaPolicy.requireUpload(SELLER, product, spy))
        .doesNotThrowAnyException();
    assertThat(asked).isFalse();
  }

  @Test
  void customerUploadsCommunityPhotosForOotdPosts() {
    UploadRequest request = new UploadRequest(MediaPurpose.COMMUNITY, "image/jpeg", 1024);
    assertThatCode(() -> MediaPolicy.requireUpload(CUSTOMER, request, CLOSED))
        .doesNotThrowAnyException();
  }

  @Test
  void staffUploadsCommunityPhotos() {
    UploadRequest request = new UploadRequest(MediaPurpose.COMMUNITY, "image/jpeg", 1024);
    assertThatCode(() -> MediaPolicy.requireUpload(STAFF_ACTOR, request, CLOSED))
        .doesNotThrowAnyException();
  }

  @Test
  void sellerUploadsWithinLimitsPass() {
    UploadRequest doc = new UploadRequest(MediaPurpose.SELLER_DOC, "image/png", 15 * 1024 * 1024);
    assertThatCode(() -> MediaPolicy.requireUpload(SELLER, doc, CLOSED)).doesNotThrowAnyException();
  }

  @Test
  void sellerDocAcceptsOnlyPdfJpegAndPng() {
    assertThat(MediaPolicy.allowedType(MediaPurpose.SELLER_DOC, "application/pdf")).isTrue();
    assertThat(MediaPolicy.allowedType(MediaPurpose.SELLER_DOC, "image/jpeg")).isTrue();
    assertThat(MediaPolicy.allowedType(MediaPurpose.SELLER_DOC, "image/png")).isTrue();
    assertThat(MediaPolicy.allowedType(MediaPurpose.SELLER_DOC, "image/webp")).isFalse();
    assertThat(MediaPolicy.allowedType(MediaPurpose.SELLER_DOC, "text/html")).isFalse();
    assertThat(MediaPolicy.allowedType(MediaPurpose.REVIEW, "application/pdf")).isFalse();
    assertThat(MediaPolicy.allowedType(MediaPurpose.REVIEW, "image/webp")).isTrue();
  }

  @Test
  void sellerDocPdfIsCappedAtDocumentLimit() {
    int cap = (int) MediaPolicy.MAX_DOCUMENT_BYTES;
    UploadRequest atCap = new UploadRequest(MediaPurpose.SELLER_DOC, "application/pdf", cap);
    UploadRequest over = new UploadRequest(MediaPurpose.SELLER_DOC, "application/pdf", cap + 1);
    assertThatCode(() -> MediaPolicy.requireUpload(SELLER, atCap, CLOSED))
        .doesNotThrowAnyException();
    assertThatThrownBy(() -> MediaPolicy.requireUpload(SELLER, over, CLOSED))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
  }

  @Test
  void rejectsOversizedImagesAndUnknownTypes() {
    UploadRequest big = new UploadRequest(MediaPurpose.REVIEW, "image/jpeg", 11 * 1024 * 1024);
    UploadRequest gif = new UploadRequest(MediaPurpose.REVIEW, "image/gif", 1024);
    assertThatThrownBy(() -> MediaPolicy.requireUpload(CUSTOMER, big, CLOSED))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> MediaPolicy.requireUpload(CUSTOMER, gif, CLOSED))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void pdfMagicBytesMustMatchDeclaredPdf() {
    assertThat(MediaPolicy.matchesDeclared("application/pdf", bytes("%PDF-1.7\n%..."))).isTrue();
    assertThat(MediaPolicy.matchesDeclared("application/pdf", bytes("<html>%PDF-"))).isFalse();
    assertThat(MediaPolicy.matchesDeclared("application/pdf", bytes("%PD"))).isFalse();
    assertThat(MediaPolicy.matchesDeclared("application/pdf", bytes(PNG_HEAD))).isFalse();
    assertThat(MediaPolicy.matchesDeclared("image/png", bytes("%PDF-1.7\n%..."))).isFalse();
    assertThat(MediaPolicy.matchesDeclared("image/png", bytes(PNG_HEAD))).isTrue();
  }

  @Test
  void keysSitUnderPurposePrefixAndQuarantine() {
    assertThat(MediaPolicy.stagingKey(MediaPurpose.RETURN, ID))
        .isEqualTo("quarantine/return/" + ID);
    assertThat(MediaPolicy.variantKey(MediaPurpose.PRODUCT, ID, ImageVariant.MEDIUM))
        .isEqualTo("product/" + ID + "/medium.webp");
    assertThat(MediaPolicy.privateKey(MediaPurpose.SELLER_DOC, ID, "application/pdf"))
        .isEqualTo("seller-doc/" + ID + "/document.pdf");
    assertThat(MediaPolicy.privateKey(MediaPurpose.SELLER_DOC, ID, "image/png"))
        .isEqualTo("seller-doc/" + ID + "/large.webp");
    assertThat(MediaPolicy.variantsFor(MediaPurpose.PRODUCT)).hasSize(3);
    assertThat(MediaPolicy.variantsFor(MediaPurpose.SELLER_DOC))
        .isEqualTo(List.of(ImageVariant.LARGE));
  }

  private static void assertForbidden(Runnable call) {
    assertThatThrownBy(call::run)
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> {
              assertThat(e.status()).isEqualTo(HttpStatus.FORBIDDEN);
              assertThat(e.code()).isEqualTo(ErrorCode.AUTH_FORBIDDEN);
            });
  }

  private static byte[] bytes(String ascii) {
    return ascii.getBytes(StandardCharsets.ISO_8859_1);
  }
}
