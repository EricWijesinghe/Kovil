package com.kovil.sellerassist.internal;

import com.kovil.ai.api.AiFeature;
import com.kovil.ai.api.AiGateway;
import com.kovil.ai.api.AiProvider.ChatMessage;
import com.kovil.ai.api.AiProvider.Completion;
import com.kovil.ai.api.AiProvider.Role;
import com.kovil.sellerassist.api.SellerAssistDtos.ListingDraftRequest;
import com.kovil.sellerassist.api.SellerAssistDtos.LocalizedText;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Writes the four locale descriptions with the model. Titles stay the seller's own. Any locale the
 * model misses or breaks falls back to the template text; no AI means the template only.
 */
@Component
class AiDraftWriter {

  private static final Logger LOG = LoggerFactory.getLogger(AiDraftWriter.class);
  private static final JsonMapper JSON = JsonMapper.builder().build();
  static final int MAX_DESCRIPTION = 300;
  static final String SYSTEM =
      "You write marketplace listing descriptions for a second-hand clothing seller in four"
          + " languages. Reply with only a JSON object with keys ko, en, zh, vi. Each value is a"
          + " short description of at most 300 characters built only from the attributes given."
          + " Do not invent facts.";

  private final AiGateway ai;

  AiDraftWriter(AiGateway ai) {
    this.ai = ai;
  }

  List<LocalizedText> compose(ListingDraftRequest clean) {
    List<LocalizedText> template = DraftComposer.compose(clean);
    try {
      Optional<Completion> reply =
          ai.converse(
              AiFeature.SELLER_ASSIST,
              SYSTEM,
              List.of(new ChatMessage(Role.USER, attributes(clean))));
      if (reply.isEmpty()) {
        return template;
      }
      JsonNode json = parse(reply.get().text());
      return json == null ? template : merge(template, json);
    } catch (RuntimeException e) {
      LOG.warn("seller draft model unavailable, using template: {}", e.getClass().getSimpleName());
      return template;
    }
  }

  private static List<LocalizedText> merge(List<LocalizedText> template, JsonNode json) {
    return template.stream()
        .map(
            t ->
                new LocalizedText(
                    t.locale(), t.title(), usable(json.path(t.locale()).asString(""), t)))
        .toList();
  }

  private static String usable(String generated, LocalizedText template) {
    String value = generated.strip();
    return value.isEmpty() || value.length() > MAX_DESCRIPTION ? template.description() : value;
  }

  /** Tolerates prose or code fences around the object; null when no object is present. */
  private static JsonNode parse(String text) {
    int start = text.indexOf('{');
    int end = text.lastIndexOf('}');
    if (start < 0 || end < start) {
      return null;
    }
    return JSON.readTree(text.substring(start, end + 1));
  }

  private static String attributes(ListingDraftRequest r) {
    List<String> photos = r.photoAltTexts() == null ? List.of() : r.photoAltTexts();
    return String.join(
        "\n",
        "product: " + nz(r.productName()),
        "brand: " + nz(r.brand()),
        "material: " + nz(r.material()),
        "color: " + nz(r.color()),
        "size: " + nz(r.size()),
        "condition: " + nz(r.condition()),
        "photos: " + String.join("; ", photos));
  }

  private static String nz(String value) {
    return value == null ? "" : value;
  }
}
