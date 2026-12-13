package com.kovil.media.internal;

import com.kovil.media.api.MediaDtos.UploadRequest;
import com.kovil.media.api.MediaPurpose;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.springframework.http.HttpStatus;

/** Upload rules, magic-byte sniffing and object key layout. Pure functions, no I/O. */
final class MediaPolicy {

  static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;
  static final long MAX_DOCUMENT_BYTES = 20L * 1024 * 1024;
  static final String PDF_MIME = "application/pdf";
  private static final Set<Role> SELLER_SIDE =
      EnumSet.of(Role.DEVELOPER, Role.ADMIN, Role.STAFF, Role.SELLER);
  private static final Set<Role> BRAND_EDITORS = EnumSet.of(Role.DEVELOPER, Role.ADMIN);
  private static final int MAGIC_LENGTH = 12;
  private static final byte[] PNG_MAGIC = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
  private static final byte[] PDF_MAGIC = "%PDF-".getBytes(StandardCharsets.US_ASCII);
  private static final String QUARANTINE = "quarantine/";
  private static final Set<String> IMAGE_TYPES =
      Set.of(Kind.JPEG.mime(), Kind.PNG.mime(), Kind.WEBP.mime());
  private static final Set<String> DOCUMENT_TYPES =
      Set.of(PDF_MIME, Kind.JPEG.mime(), Kind.PNG.mime());

  /** Accepted image types. The sniffed bytes must match the declared type. */
  enum Kind {
    JPEG("image/jpeg"),
    PNG("image/png"),
    WEBP("image/webp");

    private final String mime;

    Kind(String mime) {
      this.mime = mime;
    }

    String mime() {
      return mime;
    }
  }

  private MediaPolicy() {}

  /**
   * Checks purpose, type, size and caller before any state is written. {@code openApplicant} is
   * consulted only for a SELLER_DOC upload by a customer without a seller role.
   */
  static void requireUpload(Actor actor, UploadRequest request, BooleanSupplier openApplicant) {
    MediaPurpose purpose = request.purpose();
    if (!mayUpload(actor, purpose, openApplicant)) {
      throw new ApiException(
          HttpStatus.FORBIDDEN, ErrorCode.AUTH_FORBIDDEN, "seller role required");
    }
    if (purpose == MediaPurpose.BRAND
        && actor.roles().stream().noneMatch(BRAND_EDITORS::contains)) {
      throw new ApiException(HttpStatus.FORBIDDEN, ErrorCode.AUTH_FORBIDDEN, "admin role required");
    }
    if (!allowedType(purpose, request.contentType())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "unsupported content type");
    }
    if (request.contentLength() > limitFor(purpose)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "file too large");
    }
  }

  /** Seller-side roles pass. A customer passes for SELLER_DOC only with an open application. */
  private static boolean mayUpload(
      Actor actor, MediaPurpose purpose, BooleanSupplier openApplicant) {
    if (!needsSellerSide(purpose) || hasSellerRole(actor)) {
      return true;
    }
    return purpose == MediaPurpose.SELLER_DOC
        && actor.roles().contains(Role.CUSTOMER)
        && openApplicant.getAsBoolean();
  }

  private static boolean hasSellerRole(Actor actor) {
    return actor.roles().stream().anyMatch(SELLER_SIDE::contains);
  }

  static boolean allowedType(MediaPurpose purpose, String contentType) {
    Set<String> allowed = purpose == MediaPurpose.SELLER_DOC ? DOCUMENT_TYPES : IMAGE_TYPES;
    return allowed.contains(contentType);
  }

  static long limitFor(MediaPurpose purpose) {
    return purpose == MediaPurpose.SELLER_DOC ? MAX_DOCUMENT_BYTES : MAX_IMAGE_BYTES;
  }

  private static boolean needsSellerSide(MediaPurpose purpose) {
    return purpose == MediaPurpose.PRODUCT || purpose == MediaPurpose.SELLER_DOC;
  }

  /** Identifies the real format from magic bytes. Declared content type is never trusted alone. */
  static Optional<Kind> sniff(byte[] head) {
    if (head.length < MAGIC_LENGTH) {
      return Optional.empty();
    }
    if ((head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8 && (head[2] & 0xFF) == 0xFF) {
      return Optional.of(Kind.JPEG);
    }
    if (startsWith(head, PNG_MAGIC)) {
      return Optional.of(Kind.PNG);
    }
    boolean webp =
        new String(head, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")
            && new String(head, 8, 4, StandardCharsets.US_ASCII).equals("WEBP");
    return webp ? Optional.of(Kind.WEBP) : Optional.empty();
  }

  /** True when the bytes are the declared type: PDFs by their %PDF- header, images by sniff. */
  static boolean matchesDeclared(String declared, byte[] head) {
    if (PDF_MIME.equals(declared)) {
      return head.length >= PDF_MAGIC.length && startsWith(head, PDF_MAGIC);
    }
    return sniff(head).filter(kind -> kind.mime().equals(declared)).isPresent();
  }

  private static boolean startsWith(byte[] data, byte[] prefix) {
    for (int i = 0; i < prefix.length; i++) {
      if (data[i] != prefix[i]) {
        return false;
      }
    }
    return true;
  }

  /** Quarantine key: never served by the CDN, deleted after processing. */
  static String stagingKey(MediaPurpose purpose, UUID id) {
    return QUARANTINE + purpose.prefix() + id;
  }

  static String variantKey(MediaPurpose purpose, UUID id, ImageVariant variant) {
    return purpose.prefix() + id + "/" + variant.fileName();
  }

  /**
   * Private object a private purpose serves: the PDF original, or the large WebP variant. Lives
   * under the purpose prefix and is never a CDN path.
   */
  static String privateKey(MediaPurpose purpose, UUID id, String contentType) {
    if (PDF_MIME.equals(contentType)) {
      return purpose.prefix() + id + "/document.pdf";
    }
    return variantKey(purpose, id, ImageVariant.LARGE);
  }

  /** Public purposes get every size for the CDN. Private purposes keep only the large one. */
  static List<ImageVariant> variantsFor(MediaPurpose purpose) {
    return purpose.publicVariants() ? List.of(ImageVariant.values()) : List.of(ImageVariant.LARGE);
  }
}
