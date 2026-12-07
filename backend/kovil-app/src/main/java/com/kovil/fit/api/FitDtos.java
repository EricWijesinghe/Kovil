package com.kovil.fit.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Map;

/** Request and response bodies for the fit endpoints. */
public final class FitDtos {

  private FitDtos() {}

  /**
   * Full replace of the caller's fit profile. Metrics are kept only when bodyOptIn is true.
   * usualSizes maps category slug to size label.
   */
  public record FitProfileRequest(
      boolean bodyOptIn,
      @Min(100) @Max(250) Integer heightCm,
      @Min(25) @Max(300) Integer weightKg,
      @Pattern(regexp = "^(SLIM|AVERAGE|ATHLETIC|CURVY|PLUS)$") String bodyShape,
      @Size(max = 20) Map<@Size(max = 60) String, @Size(min = 1, max = 20) String> usualSizes) {}

  public record FitProfileView(
      boolean bodyOptIn,
      Integer heightCm,
      Integer weightKg,
      String bodyShape,
      Map<String, String> usualSizes) {}

  /**
   * size is null when there is no usable signal. confidencePercent is the share of similar buyers
   * whose fit was TRUE_TO_SIZE, null below the sample floor. basis is USUAL_SIZE, SIMILAR_BUYERS or
   * NO_DATA.
   */
  public record SizeRecommendationView(
      String size, Integer confidencePercent, int sampleSize, String basis) {}
}
