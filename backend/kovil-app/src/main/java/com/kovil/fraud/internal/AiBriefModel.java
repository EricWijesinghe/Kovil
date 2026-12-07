package com.kovil.fraud.internal;

import com.kovil.ai.api.AiFeature;
import com.kovil.ai.api.AiGateway;
import com.kovil.ai.api.AiProvider.ChatMessage;
import com.kovil.ai.api.AiProvider.Completion;
import com.kovil.ai.api.AiProvider.Role;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Owner brief via the ai gateway; falls back to the rules text when AI is off, over budget or
 * failing.
 */
@Component
class AiBriefModel implements BriefModel {

  private static final Logger LOG = LoggerFactory.getLogger(AiBriefModel.class);
  static final String SYSTEM =
      "You write a three-sentence daily operations brief for a marketplace owner, in Korean. "
          + "Use only the figures in the message. Do not invent numbers, names or causes.";

  private final AiGateway ai;

  AiBriefModel(AiGateway ai) {
    this.ai = ai;
  }

  @Override
  public Brief summarize(KpiSnapshot snapshot, String redactedPrompt) {
    try {
      Optional<Completion> reply =
          ai.converse(
              AiFeature.OPS_BRIEF, SYSTEM, List.of(new ChatMessage(Role.USER, redactedPrompt)));
      if (reply.isPresent() && !reply.get().text().isBlank()) {
        return new Brief(reply.get().text(), "BEDROCK");
      }
    } catch (RuntimeException e) {
      LOG.warn("ops brief model unavailable, using rules: {}", e.getClass().getSimpleName());
    }
    return new Brief(RulesBriefModel.render(snapshot), "RULES");
  }
}
