package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.shared.id.Ids;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Queues messages. Marketing is checked at enqueue and again at send time, so withdrawal always
 * wins.
 */
@Service
class NotifyService implements NotifyApi {

  private final NotifyMessageRepository messages;
  private final ConsentRegistry consents;
  private final RecipientDirectory recipients;
  private final InboxService inbox;
  private final KindPreferenceService kinds;

  NotifyService(
      NotifyMessageRepository messages,
      ConsentRegistry consents,
      RecipientDirectory recipients,
      InboxService inbox,
      KindPreferenceService kinds) {
    this.messages = messages;
    this.consents = consents;
    this.recipients = recipients;
    this.inbox = inbox;
    this.kinds = kinds;
  }

  @Override
  @Transactional
  public boolean enqueue(
      long userId, NotifyCategory category, TemplateKey key, Map<String, String> variables) {
    return queue(Ids.newUuidV7(), userId, category, key, variables);
  }

  /** The id is derived from the key, so the primary key rejects a second insert (ON CONFLICT). */
  @Override
  @Transactional
  public boolean enqueueOnce(
      long userId,
      NotifyCategory category,
      TemplateKey key,
      Map<String, String> variables,
      String dedupeKey) {
    String name = key.name() + ":" + userId + ":" + dedupeKey;
    UUID id = UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8));
    return queue(id, userId, category, key, variables);
  }

  private boolean queue(
      UUID id,
      long userId,
      NotifyCategory category,
      TemplateKey key,
      Map<String, String> variables) {
    if (category == NotifyCategory.MARKETING && !consents.marketingGranted(userId)) {
      return false;
    }
    if (!kinds.enabled(userId, InboxLinks.kindFor(key))) {
      return false;
    }
    String locale = recipients.find(userId).locale();
    Map<String, String> vars = Map.copyOf(variables);
    if (!messages.insert(new QueuedMessage(id, userId, category, key, locale, vars, 0))) {
      return false;
    }
    inbox.postFromTemplate(userId, key, locale, vars);
    return true;
  }
}
