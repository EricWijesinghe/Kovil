package com.kovil.media.internal;

import com.kovil.media.internal.MalwareScanner.ScanVerdict;
import com.kovil.media.internal.MediaRepository.MediaRow;
import java.io.IOException;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Worker step: claim uploads, sniff, scan, re-encode to WebP variants, then drop the quarantined
 * original. A failure marks the row FAILED and logs only the id and exception type.
 */
@Component
class MediaProcessor {

  static final int BATCH_SIZE = 10;
  private static final Logger LOG = LoggerFactory.getLogger(MediaProcessor.class);
  private static final String WEBP = "image/webp";
  private static final String PDF = MediaPolicy.PDF_MIME;

  private final MediaRepository repo;
  private final ObjectStorage storage;
  private final MalwareScanner scanner;
  private final ImageTranscoder transcoder;
  private final Clock clock;

  MediaProcessor(
      MediaRepository repo,
      ObjectStorage storage,
      MalwareScanner scanner,
      ImageTranscoder transcoder,
      Clock clock) {
    this.repo = repo;
    this.storage = storage;
    this.scanner = scanner;
    this.transcoder = transcoder;
    this.clock = clock;
  }

  /** Returns how many uploads this pass claimed. Zero when no real store is configured. */
  int processBatch() {
    if (!storage.enabled()) {
      return 0;
    }
    List<MediaRow> batch = repo.claimBatch(BATCH_SIZE, clock.instant());
    batch.forEach(this::processSafely);
    return batch.size();
  }

  private void processSafely(MediaRow row) {
    try {
      process(row);
    } catch (IOException | RuntimeException e) {
      LOG.warn("media {} processing failed: {}", row.id(), e.getClass().getSimpleName());
      repo.markFailed(row.id(), clock.instant());
    }
  }

  private void process(MediaRow row) throws IOException {
    String staging = MediaPolicy.stagingKey(row.purpose(), row.id());
    byte[] bytes = storage.read(staging);
    Optional<String> reason = rejectionReason(row, bytes);
    if (reason.isPresent()) {
      reject(row, staging, reason.get());
      return;
    }
    if (PDF.equals(row.contentType())) {
      keepDocument(row, staging, bytes);
      return;
    }
    ImageTranscoder.Encoded encoded;
    try {
      encoded = transcoder.transcode(bytes, MediaPolicy.variantsFor(row.purpose()));
    } catch (IOException unreadable) {
      reject(row, staging, "unreadable image");
      return;
    }
    writeVariants(row, encoded.variants());
    repo.markReady(row.id(), encoded.width(), encoded.height(), clock.instant());
    storage.delete(staging);
  }

  private Optional<String> rejectionReason(MediaRow row, byte[] bytes) {
    if (bytes.length > row.declaredBytes()) {
      return Optional.of("size mismatch");
    }
    if (!MediaPolicy.matchesDeclared(row.contentType(), bytes)) {
      return Optional.of("unsupported content");
    }
    if (scanner.scan(bytes) == ScanVerdict.INFECTED) {
      return Optional.of("malware detected");
    }
    return Optional.empty();
  }

  /** PDFs are not re-encoded: the scanned original is kept under its private key. */
  private void keepDocument(MediaRow row, String staging, byte[] bytes) {
    storage.write(MediaPolicy.privateKey(row.purpose(), row.id(), PDF), bytes, PDF);
    repo.markReady(row.id(), null, null, clock.instant());
    storage.delete(staging);
  }

  private void reject(MediaRow row, String staging, String reason) {
    repo.markRejected(row.id(), reason, clock.instant());
    storage.delete(staging);
  }

  private void writeVariants(MediaRow row, Map<ImageVariant, byte[]> variants) {
    variants.forEach(
        (variant, data) ->
            storage.write(MediaPolicy.variantKey(row.purpose(), row.id(), variant), data, WEBP));
  }
}
