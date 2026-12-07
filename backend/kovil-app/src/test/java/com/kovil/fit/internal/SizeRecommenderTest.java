package com.kovil.fit.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.fit.internal.SizeRecommender.FitCounts;
import java.util.List;
import org.junit.jupiter.api.Test;

class SizeRecommenderTest {

  private static final List<String> CHART = List.of("S", "M", "L", "XL");

  @Test
  void usualSizeWithoutBuyerSignalHasNoConfidence() {
    var result = SizeRecommender.recommend(CHART, "M", FitCounts.NONE);

    assertThat(result.size()).isEqualTo("M");
    assertThat(result.confidencePercent()).isNull();
    assertThat(result.basis()).isEqualTo("USUAL_SIZE");
  }

  @Test
  void majoritySmallVotesMoveUpAndReportConfidence() {
    var counts = new FitCounts(10, 3, 6, 1);

    var result = SizeRecommender.recommend(CHART, "M", counts);

    assertThat(result.size()).isEqualTo("L");
    assertThat(result.confidencePercent()).isEqualTo(30);
    assertThat(result.sampleSize()).isEqualTo(10);
  }

  @Test
  void majorityLargeVotesMoveDownAndClampAtSmallest() {
    var counts = new FitCounts(6, 2, 0, 4);

    assertThat(SizeRecommender.recommend(CHART, "M", counts).size()).isEqualTo("S");
    assertThat(SizeRecommender.recommend(CHART, "S", counts).size()).isEqualTo("S");
  }

  @Test
  void clampsAtLargestSize() {
    var counts = new FitCounts(5, 5, 5, 0);

    assertThat(SizeRecommender.recommend(CHART, "XL", counts).size()).isEqualTo("XL");
  }

  @Test
  void unknownUsualSizeWithEnoughBuyersUsesChartMidpoint() {
    var counts = new FitCounts(5, 5, 0, 0);

    var result = SizeRecommender.recommend(CHART, "Large", counts);

    assertThat(result.size()).isEqualTo("L");
    assertThat(result.basis()).isEqualTo("CHART_MIDPOINT");
    assertThat(result.confidencePercent()).isEqualTo(100);
  }

  @Test
  void noUsableSignalReturnsNoData() {
    var result = SizeRecommender.recommend(CHART, null, new FitCounts(4, 4, 0, 0));

    assertThat(result.size()).isNull();
    assertThat(result.basis()).isEqualTo("NO_DATA");
    assertThat(result.confidencePercent()).isNull();
  }

  @Test
  void emptyChartReturnsNoData() {
    var result = SizeRecommender.recommend(List.of(), "M", new FitCounts(9, 9, 0, 0));

    assertThat(result.size()).isNull();
    assertThat(result.basis()).isEqualTo("NO_DATA");
  }
}
