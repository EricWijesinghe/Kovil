package com.kovil.supportassist.internal;

import com.kovil.ai.api.AiFeature;
import com.kovil.ai.api.AiGateway;
import com.kovil.ai.api.AiProvider.ChatMessage;
import com.kovil.ai.api.AiProvider.Role;
import com.kovil.supportassist.internal.FaqRepository.FaqPage;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Answers from FAQ excerpts only, after consent (ADR-037). Empty when AI is off, over budget,
 * failing, or the model replies UNSURE; the caller then hands off to a human.
 */
@Component
class AiSupportModel {

  static final String UNSURE = "UNSURE";
  static final int MAX_CONTEXT_PAGES = 5;
  static final int MAX_EXCERPT = 500;
  static final String SYSTEM =
      "You answer marketplace customer-support questions in the customer's language, using only"
          + " the FAQ excerpts provided. If the excerpts do not answer the question, reply with"
          + " exactly UNSURE. Do not ask for personal data.";

  private static final Logger LOG = LoggerFactory.getLogger(AiSupportModel.class);

  private final AiGateway ai;

  AiSupportModel(AiGateway ai) {
    this.ai = ai;
  }

  /** Receives the redacted question; the FAQ text is ours, not user data. */
  Optional<String> answer(String redactedQuestion, List<FaqPage> faqs) {
    if (faqs.isEmpty()) {
      return Optional.empty();
    }
    String excerpts =
        faqs.stream()
            .limit(MAX_CONTEXT_PAGES)
            .map(f -> f.title() + "\n" + truncate(f.bodyText(), MAX_EXCERPT))
            .collect(Collectors.joining("\n---\n"));
    String message = "FAQ excerpts:\n" + excerpts + "\n\nQuestion: " + redactedQuestion;
    try {
      return ai.converse(AiFeature.SUPPORT, SYSTEM, List.of(new ChatMessage(Role.USER, message)))
          .map(c -> c.text().strip())
          .filter(t -> !t.isEmpty() && !UNSURE.equals(t));
    } catch (RuntimeException e) {
      LOG.warn("support model unavailable, handing off: {}", e.getClass().getSimpleName());
      return Optional.empty();
    }
  }

  private static String truncate(String value, int max) {
    return value.length() <= max ? value : value.substring(0, max);
  }
}
