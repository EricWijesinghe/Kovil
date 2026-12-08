package com.kovil.media.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Polls the upload queue. Runs in every node; SKIP LOCKED keeps claims disjoint. */
@Component
class MediaProcessingJob {

  static final long SCAN_INTERVAL_MS = 15_000L;

  private final MediaProcessor processor;

  MediaProcessingJob(MediaProcessor processor) {
    this.processor = processor;
  }

  @HeartbeatJob("media-processing")
  @Scheduled(fixedDelay = SCAN_INTERVAL_MS)
  void processQueue() {
    processor.processBatch();
  }
}
