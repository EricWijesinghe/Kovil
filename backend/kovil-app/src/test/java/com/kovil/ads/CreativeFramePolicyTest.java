package com.kovil.ads;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CreativeFramePolicyTest {

  @Test
  void servedOnlyWhenHostMatchesUsercontentOrigin() {
    assertThat(
            CreativeFramePolicy.servedFrom(
                "ads-usercontent.example", "https://ads-usercontent.example"))
        .isTrue();
    assertThat(CreativeFramePolicy.servedFrom("api.example", "https://ads-usercontent.example"))
        .isFalse();
  }

  @Test
  void unconfiguredOriginFailsClosed() {
    assertThat(CreativeFramePolicy.servedFrom("ads-usercontent.example", "")).isFalse();
    assertThat(CreativeFramePolicy.servedFrom(null, "https://ads-usercontent.example")).isFalse();
    assertThat(CreativeFramePolicy.servedFrom("x", "not a url %%")).isFalse();
  }

  @Test
  void cspDeniesEverythingButMediaAndFramingByWebOrigin() {
    String csp = CreativeFramePolicy.csp("https://kovil.example", "https://media.kovil.example");
    assertThat(csp)
        .isEqualTo(
            "default-src 'none'; img-src https://media.kovil.example; style-src 'unsafe-inline'; "
                + "frame-ancestors https://kovil.example");
    assertThat(CreativeFramePolicy.csp("https://kovil.example", "")).contains("img-src 'none'");
  }
}
