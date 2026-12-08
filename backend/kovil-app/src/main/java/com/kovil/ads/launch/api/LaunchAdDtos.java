package com.kovil.ads.launch.api;

import com.kovil.ads.launch.LaunchAd;
import com.kovil.ads.launch.LaunchAdService;
import java.util.UUID;

final class LaunchAdDtos {

  private LaunchAdDtos() {}

  /** One creative. The client renders it full screen and enables skip after the countdown. */
  record LaunchResponse(
      UUID adId, String mediaKind, String mediaUrl, String ctaDeepLink, int countdownSeconds) {

    static LaunchResponse from(LaunchAdService.Decision decision) {
      LaunchAd ad = decision.ad();
      return new LaunchResponse(
          ad.id(),
          ad.mediaKind(),
          ad.mediaUrl(),
          ad.ctaDeepLink(),
          decision.countdownSeconds());
    }
  }

  /** kind is one of IMPRESSION, CLICK, SKIP, CLOSE. Validated in the controller. */
  record EventRequest(UUID adId, String deviceId, String kind) {}
}
