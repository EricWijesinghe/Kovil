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
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class MediaPolicyTest {

  private static final Actor CUSTOMER = new Actor(1L, EnumSet.of(Role.CUSTOMER));
  private static final Actor SELLER = new Actor(2L, EnumSet.of(Role.SELLER));
  private static final Actor STAFF_ACTOR = new Actor(3L, EnumSet.of(Role.STAFF));
  private static final UUID ID = UUID.fromString("0190a000-0000-7000-8000-000000000001");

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
    assertThatThrownBy(() -> MediaPolicy.requireUpload(CUSTOMER, request))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.FORBIDDEN));
  }

  @Test
  void customerCannotUploadCommunityPhotos() {
    UploadRequest request = new UploadRequest(MediaPurpose.COMMUNITY, "image/jpeg", 1024);
    assertThatThrownBy(() -> MediaPolicy.requireUpload(CUSTOMER, request))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.FORBIDDEN));
  }

  @Test
  void staffUploadsCommunityPhotos() {
    UploadRequest request = new UploadRequest(MediaPurpose.COMMUNITY, "image/jpeg", 1024);
    assertThatCode(() -> MediaPolicy.requireUpload(STAFF_ACTOR, request))
        .doesNotThrowAnyException();
  }

  @Test
  void sellerUploadsWithinLimitsPass() {
    UploadRequest doc = new UploadRequest(MediaPurpose.SELLER_DOC, "image/png", 15 * 1024 * 1024);
    assertThatCode(() -> MediaPolicy.requireUpload(SELLER, doc)).doesNotThrowAnyException();
  }

  @Test
  void rejectsOversizedImagesAndUnknownTypes() {
    UploadRequest big = new UploadRequest(MediaPurpose.REVIEW, "image/jpeg", 11 * 1024 * 1024);
    UploadRequest gif = new UploadRequest(MediaPurpose.REVIEW, "image/gif", 1024);
    assertThatThrownBy(() -> MediaPolicy.requireUpload(CUSTOMER, big))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> MediaPolicy.requireUpload(CUSTOMER, gif))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void keysSitUnderPurposePrefixAndQuarantine() {
    assertThat(MediaPolicy.stagingKey(MediaPurpose.RETURN, ID))
        .isEqualTo("quarantine/return/" + ID);
    assertThat(MediaPolicy.variantKey(MediaPurpose.PRODUCT, ID, ImageVariant.MEDIUM))
        .isEqualTo("product/" + ID + "/medium.webp");
    assertThat(MediaPolicy.variantsFor(MediaPurpose.PRODUCT)).hasSize(3);
    assertThat(MediaPolicy.variantsFor(MediaPurpose.SELLER_DOC))
        .isEqualTo(List.of(ImageVariant.LARGE));
  }

  private static byte[] bytes(String ascii) {
    return ascii.getBytes(StandardCharsets.ISO_8859_1);
  }
}
