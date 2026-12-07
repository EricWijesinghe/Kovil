package com.kovil.integration.juso.internal;

import com.kovil.address.api.AddressSearchUnavailableException;
import java.util.ArrayList;
import java.util.List;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Maps juso's results JSON. Any errorCode other than "0" counts as a failure. */
final class JusoResponseParser {

  private static final String OK_CODE = "0";

  private JusoResponseParser() {}

  static List<JusoAddress> parse(String body) {
    JsonNode results = results(body);
    if (!OK_CODE.equals(results.path("common").path("errorCode").asString())) {
      throw new AddressSearchUnavailableException();
    }
    List<JusoAddress> out = new ArrayList<>();
    for (JsonNode node : results.path("juso")) {
      out.add(
          new JusoAddress(
              text(node, "roadAddr"),
              text(node, "jibunAddr"),
              text(node, "zipNo"),
              text(node, "admCd")));
    }
    return List.copyOf(out);
  }

  private static JsonNode results(String body) {
    try {
      return JsonMapper.shared().readTree(body).path("results");
    } catch (JacksonException e) {
      throw new AddressSearchUnavailableException();
    }
  }

  private static String text(JsonNode node, String field) {
    return node.path(field).asString();
  }
}
