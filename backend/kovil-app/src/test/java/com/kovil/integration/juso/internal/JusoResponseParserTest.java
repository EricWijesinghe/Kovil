package com.kovil.integration.juso.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.address.api.AddressSearchUnavailableException;
import java.util.List;
import org.junit.jupiter.api.Test;

class JusoResponseParserTest {

  @Test
  void mapsCandidatesWhenErrorCodeIsZero() {
    String body =
        """
        {"results":{"common":{"errorCode":"0"},"juso":[
          {"roadAddr":"서울 테헤란로 1","jibunAddr":"역삼동 1","zipNo":"06200","admCd":"1168010100","engAddr":"x"}
        ]}}
        """;

    List<JusoAddress> out = JusoResponseParser.parse(body);

    assertThat(out).containsExactly(new JusoAddress("서울 테헤란로 1", "역삼동 1", "06200", "1168010100"));
  }

  @Test
  void emptyJusoArrayIsNoHits() {
    String body = "{\"results\":{\"common\":{\"errorCode\":\"0\"},\"juso\":[]}}";

    assertThat(JusoResponseParser.parse(body)).isEmpty();
  }

  @Test
  void nonZeroErrorCodeIsUnavailable() {
    String body =
        "{\"results\":{\"common\":{\"errorCode\":\"E0001\",\"errorMessage\":\"bad key\"}}}";

    assertThatThrownBy(() -> JusoResponseParser.parse(body))
        .isInstanceOf(AddressSearchUnavailableException.class);
  }

  @Test
  void malformedBodyIsUnavailable() {
    assertThatThrownBy(() -> JusoResponseParser.parse("<html>"))
        .isInstanceOf(AddressSearchUnavailableException.class);
  }
}
