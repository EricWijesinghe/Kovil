package com.kovil.notify.internal;

import com.kovil.notify.api.InboxApi;
import com.kovil.notify.api.InboxDtos.Item;
import com.kovil.notify.api.InboxDtos.Page;
import com.kovil.notify.api.InboxPost;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.id.Ids;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * In-app inbox. MARKETING kinds need the same marketing consent as push/SMS. Withdrawal stops new
 * items but keeps existing ones.
 */
@Service
public class InboxService implements InboxApi {

  static final int MAX_LIMIT = 50;

  private final InboxRepository inbox;
  private final ConsentRegistry consents;

  InboxService(InboxRepository inbox, ConsentRegistry consents) {
    this.inbox = inbox;
    this.consents = consents;
  }

  @Override
  @Transactional
  public boolean post(InboxPost post) {
    if (post.kind().category() == NotifyCategory.MARKETING
        && !consents.marketingGranted(post.userId())) {
      return false;
    }
    inbox.insert(Ids.newUuidV7(), post.userId(), post);
    return true;
  }

  /** Mirrors a queued template into the inbox. Called after the enqueue consent check passed. */
  @Transactional
  void postFromTemplate(long userId, TemplateKey key, String locale, Map<String, String> vars) {
    TemplateCatalog.Rendered text = TemplateCatalog.render(key, locale, vars);
    boolean deal = key == TemplateKey.WISHLIST_PRICE_DROP;
    post(
        new InboxPost(
            userId,
            InboxLinks.kindFor(key),
            text.title(),
            text.body(),
            InboxLinks.deepLink(key, vars),
            deal ? https(vars.get("imageUrl")) : null,
            deal ? discount(vars.get("percent")) : null));
  }

  /** Only https photos reach the inbox; anything else is dropped rather than failing the alert. */
  static String https(String url) {
    return url != null && url.startsWith("https://") ? url : null;
  }

  /** Discount rate in 1..99, or null when the template value is missing or out of range. */
  static Integer discount(String percent) {
    try {
      int value = Integer.parseInt(percent);
      return value >= 1 && value <= 99 ? value : null;
    } catch (NumberFormatException ex) {
      return null;
    }
  }

  public Page page(long userId, UUID before, int limit) {
    int size = clamp(limit);
    List<Item> items = inbox.page(userId, before, size + 1);
    UUID next = items.size() > size ? items.get(size - 1).id() : null;
    List<Item> shown = items.size() > size ? items.subList(0, size) : items;
    return new Page(shown, inbox.unreadCount(userId), next);
  }

  public long unreadCount(long userId) {
    return inbox.unreadCount(userId);
  }

  @Transactional
  public void markRead(long userId, UUID id) {
    if (inbox.markRead(userId, id) == 0) {
      throw ProblemException.notFound("inbox item not found");
    }
  }

  @Transactional
  public long markAllRead(long userId) {
    return inbox.markAllRead(userId);
  }

  static int clamp(int limit) {
    return Math.clamp(limit, 1, MAX_LIMIT);
  }
}
