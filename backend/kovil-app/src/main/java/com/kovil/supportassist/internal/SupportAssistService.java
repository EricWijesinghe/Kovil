package com.kovil.supportassist.internal;

import com.kovil.ai.api.PiiRedactor;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.supportassist.api.SupportAssistDtos.Answer;
import com.kovil.supportassist.api.SupportAssistDtos.AskRequest;
import com.kovil.supportassist.api.SupportAssistDtos.FaqSource;
import com.kovil.supportassist.api.SupportAssistDtos.OrderStatusLine;
import com.kovil.supportassist.internal.FaqRepository.FaqPage;
import com.kovil.system.api.FeatureFlags;
import com.kovil.system.api.FlagSubject;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * One chat turn: flag and consent gates, validation, redaction, then order status, FAQ, a model
 * answer grounded in FAQ excerpts (AI only, env-gated), or a human ticket when unsure.
 */
@Service
public class SupportAssistService {

  static final String FLAG_KEY = "ai.support_assistant";
  static final String DEFAULT_LOCALE = "ko";
  private static final Set<String> LOCALES = Set.of("ko", "en", "zh", "vi");
  private static final int MAX_MESSAGE = 500;
  private static final int MAX_SUMMARY = 500;
  private static final int MAX_ANSWER = 400;
  private static final int FAQ_LIMIT = 200;
  private static final int ORDER_LIMIT = 3;
  private static final String FAQ_INTENT = "FAQ";
  private static final String ORDER_INTENT = "ORDER_STATUS";
  private static final String HANDOFF_INTENT = "HANDOFF";
  private static final String HANDOFF_TEXT =
      "I am not sure about this. A support agent has your question and will follow up.";
  private static final String NO_ORDERS_TEXT = "No orders found for this account.";
  private static final String ORDERS_TEXT = "Status of your most recent orders:";

  private final FeatureFlags featureFlags;
  private final ConsentService consent;
  private final FaqRepository faqs;
  private final OrderStatusRepository orders;
  private final TicketRepository tickets;
  private final AiSupportModel model;

  public SupportAssistService(
      FeatureFlags featureFlags,
      ConsentService consent,
      FaqRepository faqs,
      OrderStatusRepository orders,
      TicketRepository tickets,
      AiSupportModel model) {
    this.featureFlags = featureFlags;
    this.consent = consent;
    this.faqs = faqs;
    this.orders = orders;
    this.tickets = tickets;
    this.model = model;
  }

  public Answer ask(Actor actor, AskRequest request) {
    requireFlag(actor);
    consent.requireConsent(actor.userId());
    AskRequest clean = validate(request);
    String text = PiiRedactor.redact(clean.message());
    if (IntentClassifier.isOrderStatus(text)) {
      return orderStatus(actor.userId());
    }
    List<FaqPage> published = faqs.published(clean.locale(), FAQ_LIMIT);
    Optional<FaqPage> hit = FaqScorer.best(published, text);
    if (hit.isPresent()) {
      return faqAnswer(hit.get());
    }
    return generated(text, published).orElseGet(() -> handoff(actor.userId(), text));
  }

  private Optional<Answer> generated(String redactedText, List<FaqPage> published) {
    return model
        .answer(redactedText, published)
        .map(t -> new Answer(FAQ_INTENT, truncate(t, MAX_ANSWER), List.of(), List.of(), null));
  }

  private Answer orderStatus(long userId) {
    List<OrderStatusLine> lines = orders.recentForBuyer(userId, ORDER_LIMIT);
    String text = lines.isEmpty() ? NO_ORDERS_TEXT : ORDERS_TEXT;
    return new Answer(ORDER_INTENT, text, List.of(), lines, null);
  }

  private Answer faqAnswer(FaqPage page) {
    FaqSource source = new FaqSource(page.slug(), page.title());
    return new Answer(
        FAQ_INTENT, truncate(page.bodyText(), MAX_ANSWER), List.of(source), List.of(), null);
  }

  private Answer handoff(long userId, String redactedText) {
    UUID ticketId = UUID.randomUUID();
    tickets.insert(ticketId, userId, truncate(redactedText, MAX_SUMMARY));
    return new Answer(HANDOFF_INTENT, HANDOFF_TEXT, List.of(), List.of(), ticketId);
  }

  private void requireFlag(Actor actor) {
    Set<String> roles =
        actor.roles().stream().map(Role::name).collect(Collectors.toUnmodifiableSet());
    FlagSubject subject = new FlagSubject(String.valueOf(actor.userId()), roles, null);
    if (!featureFlags.isEnabled(FLAG_KEY, subject)) {
      throw new ApiException(
          HttpStatus.NOT_FOUND, ErrorCode.FEATURE_DISABLED, "Support assistant is not enabled");
    }
  }

  static AskRequest validate(AskRequest request) {
    if (request == null || request.message() == null || request.message().isBlank()) {
      throw invalid("message");
    }
    if (request.message().length() > MAX_MESSAGE) {
      throw invalid("message length");
    }
    String locale = request.locale() == null ? DEFAULT_LOCALE : request.locale();
    if (!LOCALES.contains(locale)) {
      throw invalid("locale");
    }
    return new AskRequest(request.message().strip(), locale);
  }

  private static String truncate(String value, int max) {
    return value.length() <= max ? value : value.substring(0, max);
  }

  private static ApiException invalid(String field) {
    return new ApiException(
        HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "Invalid " + field);
  }
}
