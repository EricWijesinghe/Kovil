package com.kovil.privacy.internal;

import com.kovil.privacy.api.PrivacyDtos.ExportView;
import com.kovil.privacy.internal.ExportRepository.ExportRow;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.UserAccounts;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Request, status and signed download of a personal-data export. Downloads check the HMAC and
 * expiry.
 */
@Service
public class ExportService {

  static final Duration LINK_TTL = Duration.ofMinutes(15);
  private static final String STATUS_READY = "READY";
  private static final String STATUS_PENDING = "PENDING";
  private static final String DOWNLOAD_PATH = "/v1/me/privacy/exports/%s/download?exp=%d&sig=%s";

  private final ExportRepository exports;
  private final ExportSigner signer;
  private final ObjectProvider<ExportStorage> storage;
  private final UserAccounts accounts;
  private final Clock clock;

  public ExportService(
      ExportRepository exports,
      ExportSigner signer,
      ObjectProvider<ExportStorage> storage,
      UserAccounts accounts,
      Clock clock) {
    this.exports = exports;
    this.signer = signer;
    this.storage = storage;
    this.accounts = accounts;
    this.clock = clock;
  }

  public ExportView request(UUID publicId) {
    long userId = accounts.require(publicId).id();
    requireStorage();
    Instant now = clock.instant();
    UUID id = Ids.newUuidV7();
    try {
      exports.insertPending(id, userId, now);
    } catch (DuplicateKeyException e) {
      throw new ApiException(
          HttpStatus.CONFLICT, ErrorCode.VALIDATION_FAILED, "An export is already in progress");
    }
    return new ExportView(id, STATUS_PENDING, now, null, null);
  }

  public ExportView get(UUID publicId, UUID exportId) {
    long userId = accounts.require(publicId).id();
    ExportRow row =
        exports.find(exportId).filter(r -> r.userId() == userId).orElseThrow(this::notFound);
    return view(row);
  }

  /** Signed download. The HMAC binds the export id and expiry, so no session is needed. */
  public byte[] download(UUID exportId, long expEpochSecond, String signature) {
    if (!signer.verify(exportId, expEpochSecond, signature)) {
      throw new ApiException(
          HttpStatus.FORBIDDEN, ErrorCode.AUTH_FORBIDDEN, "Link invalid or expired");
    }
    ExportRow row =
        exports
            .find(exportId)
            .filter(r -> STATUS_READY.equals(r.status()))
            .orElseThrow(this::notFound);
    if (!row.expiresAt().isAfter(clock.instant())) {
      throw notFound();
    }
    return requireStorage().get(row.objectKey());
  }

  private ExportView view(ExportRow row) {
    Instant now = clock.instant();
    boolean ready = STATUS_READY.equals(row.status()) && row.expiresAt().isAfter(now);
    if (!ready) {
      return new ExportView(row.id(), row.status(), row.requestedAt(), row.expiresAt(), null);
    }
    Instant linkExpiry = now.plus(LINK_TTL);
    if (linkExpiry.isAfter(row.expiresAt())) {
      linkExpiry = row.expiresAt();
    }
    String url =
        DOWNLOAD_PATH.formatted(
            row.id(), linkExpiry.getEpochSecond(), signer.sign(row.id(), linkExpiry));
    return new ExportView(row.id(), row.status(), row.requestedAt(), row.expiresAt(), url);
  }

  private ExportStorage requireStorage() {
    ExportStorage store = storage.getIfAvailable();
    if (store == null) {
      throw new ApiException(
          HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.FEATURE_DISABLED, "Data export is disabled");
    }
    return store;
  }

  private ApiException notFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Export not found");
  }
}
