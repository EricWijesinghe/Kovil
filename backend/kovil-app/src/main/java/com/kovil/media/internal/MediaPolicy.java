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
import org.springframework.http.HttpStatus;

/** Upload rules, magic-byte sniffing and object key layout. Pure functions, no I/O. */
final class MediaPolicy {

  static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;
  static final long MAX_DOCUMENT_BYTES = 20L * 1024 * 1024;
  private static final Set<Role> SELLER_SIDE =
      EnumSet.of(Role.DEVELOPER, Role.ADMIN, Role.STAFF, Role.SELLER);

  /** Community photos are published by staff only; members cannot put media on the public CDN. */
  private static final Set<Role> STAFF = EnumSet.of(Role.DEVELOPER, Role.ADMIN, Role.STAFF);

  private static final int MAGIC_LENGTH = 12;
  private static final byte[] PNG_MAGIC = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
  private static final String QUARANTINE = "quarantine/";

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

  /** Checks purpose, type, size and seller role before any state is written. */
  static void requireUpload(Actor actor, UploadRequest request) {
    if (!allowedType(request.contentType())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "unsupported content type");
    }
    if (request.contentLength() > limitFor(request.purpose())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "file too large");
    }
    if (needsSellerSide(request.purpose())
        && actor.roles().stream().noneMatch(SELLER_SIDE::contains)) {
      throw new ApiException(
          HttpStatus.FORBIDDEN, ErrorCode.AUTH_FORBIDDEN, "seller role required");
    }
    if (request.purpose() == MediaPurpose.COMMUNITY
        && actor.roles().stream().noneMatch(STAFF::contains)) {
      throw new ApiException(HttpStatus.FORBIDDEN, ErrorCode.AUTH_FORBIDDEN, "staff role required");
    }
  }

  static boolean allowedType(String contentType) {
    return List.of(Kind.JPEG.mime(), Kind.PNG.mime(), Kind.WEBP.mime()).contains(contentType);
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

  /** Public purposes get every size for the CDN. Private purposes keep only the large one. */
  static List<ImageVariant> variantsFor(MediaPurpose purpose) {
    return purpose.publicVariants() ? List.of(ImageVariant.values()) : List.of(ImageVariant.LARGE);
  }
}
