package com.kovil.media.internal;

import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaDtos.MediaAssetView;
import com.kovil.media.api.MediaDtos.UploadRequest;
import com.kovil.media.api.MediaDtos.UploadTicket;
import com.kovil.media.api.MediaPurpose;
import com.kovil.media.api.MediaView;
import com.kovil.media.api.OpenSellerApplicationQuery;
import com.kovil.media.internal.MediaRepository.MediaRow;
import com.kovil.shared.id.Ids;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import com.kovil.shared.security.Actor;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/** Upload ticket, completion, status and the module API. Every caller lookup is owner-scoped. */
@Service
public class MediaService implements MediaApi {

  static final RateRule UPLOAD_RULE = new RateRule("media.upload", 30, Duration.ofHours(1));
  private static final String PENDING_UPLOAD = "PENDING_UPLOAD";

  private final MediaRepository repo;
  private final ObjectStorage storage;
  private final MediaProperties props;
  private final RateLimiter limiter;
  private final Clock clock;
  private final MediaViews views;
  private final OpenSellerApplicationQuery applications;

  public MediaService(
      MediaRepository repo,
      ObjectStorage storage,
      MediaProperties props,
      RateLimiter limiter,
      Clock clock,
      MediaViews views,
      OpenSellerApplicationQuery applications) {
    this.repo = repo;
    this.storage = storage;
    this.props = props;
    this.limiter = limiter;
    this.clock = clock;
    this.views = views;
    this.applications = applications;
  }

  /** Records a PENDING_UPLOAD row and returns a presigned PUT bound to type and exact length. */
  public UploadTicket createUpload(Actor actor, UploadRequest request) {
    MediaPolicy.requireUpload(
        actor, request, () -> applications.hasOpenApplication(actor.userId()));
    limiter.consume(String.valueOf(actor.userId()), UPLOAD_RULE);
    requireStorage();
    UUID id = Ids.newUuidV7();
    Instant now = clock.instant();
    repo.insert(
        id, actor.userId(), request.purpose(), request.contentType(), request.contentLength(), now);
    String url =
        storage.presignPut(
            MediaPolicy.stagingKey(request.purpose(), id),
            request.contentType(),
            request.contentLength(),
            props.uploadTtl());
    return new UploadTicket(
        id, url, "PUT", Map.of("Content-Type", request.contentType()), now.plus(props.uploadTtl()));
  }

  /** Verifies the staged object, then hands off to the worker. Repeat calls are idempotent. */
  public MediaAssetView complete(long ownerId, UUID id) {
    MediaRow row = owned(ownerId, id);
    if (PENDING_UPLOAD.equals(row.status())) {
      verifyStaged(row);
      repo.markUploaded(id, clock.instant());
    }
    return get(ownerId, id);
  }

  public MediaAssetView get(long ownerId, UUID id) {
    return views.asset(owned(ownerId, id));
  }

  @Override
  public void requireReadyOwned(long ownerId, MediaPurpose purpose, List<UUID> ids) {
    if (new HashSet<>(ids).size() != ids.size()) {
      throw MediaErrors.invalid("duplicate media id");
    }
    for (UUID id : ids) {
      MediaRow row = owned(ownerId, id);
      if (row.purpose() != purpose || !isReady(row)) {
        throw MediaErrors.invalid("media is not a ready upload for this purpose");
      }
    }
  }

  @Override
  public List<MediaView> publicViews(List<UUID> ids) {
    if (ids.isEmpty()) {
      return List.of();
    }
    Map<UUID, MediaRow> byId =
        repo.findByIds(ids).stream().collect(Collectors.toMap(MediaRow::id, Function.identity()));
    return ids.stream()
        .map(byId::get)
        .filter(Objects::nonNull)
        .filter(MediaViews::isPublicReady)
        .map(views::publicView)
        .toList();
  }

  /** Staff KYC review: READY private asset, any moderation state, no-store, capped TTL. */
  @Override
  public Optional<ReviewUrl> signedReviewUrl(long ownerId, MediaPurpose purpose, UUID id) {
    return repo.findByIds(List.of(id)).stream()
        .filter(row -> row.ownerId() == ownerId)
        .filter(row -> row.purpose() == purpose && MediaViews.READY.equals(row.status()))
        .findFirst()
        .map(this::reviewUrl);
  }

  private ReviewUrl reviewUrl(MediaRow row) {
    String key = MediaPolicy.variantKey(row.purpose(), row.id(), ImageVariant.LARGE);
    String url = storage.presignGetNoStore(key, REVIEW_URL_TTL);
    return new ReviewUrl(url, clock.instant().plus(REVIEW_URL_TTL), row.moderationStatus());
  }

  @Override
  public Map<UUID, String> signedUrls(MediaPurpose purpose, List<UUID> ids) {
    if (ids.isEmpty()) {
      return Map.of();
    }
    Map<UUID, String> urls = new HashMap<>();
    for (MediaRow row : repo.findByIds(ids)) {
      if (row.purpose() == purpose && isReady(row)) {
        urls.put(row.id(), views.asset(row).urls().get("large"));
      }
    }
    return urls;
  }

  private MediaRow owned(long ownerId, UUID id) {
    return repo.findOwned(id, ownerId).orElseThrow(MediaErrors::notFound);
  }

  private static boolean isReady(MediaRow row) {
    return MediaViews.READY.equals(row.status())
        && MediaViews.APPROVED.equals(row.moderationStatus());
  }

  private void verifyStaged(MediaRow row) {
    requireStorage();
    String key = MediaPolicy.stagingKey(row.purpose(), row.id());
    ObjectStorage.StoredObject staged =
        storage.head(key).orElseThrow(() -> MediaErrors.conflict("upload not found"));
    if (staged.size() != row.declaredBytes() || !row.contentType().equals(staged.contentType())) {
      storage.delete(key);
      repo.markRejected(row.id(), "object does not match declared upload", clock.instant());
      throw MediaErrors.invalid("uploaded object does not match declared size or type");
    }
  }

  private void requireStorage() {
    if (!storage.enabled()) {
      throw MediaErrors.unavailable();
    }
  }
}
