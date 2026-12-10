package com.kovil.notify.internal;

import com.kovil.catalog.api.ProductPhotoApi;
import com.kovil.notify.api.InboxApi;
import com.kovil.notify.api.InboxDtos.Item;
import com.kovil.notify.api.InboxDtos.Page;
import com.kovil.notify.api.InboxKind;
import com.kovil.notify.api.InboxPost;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.id.Ids;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
  private final ProductPhotoApi photos;
  private final KindPreferenceService kinds;

  InboxService(
      InboxRepository inbox,
      ConsentRegistry consents,
      ProductPhotoApi photos,
      KindPreferenceService kinds) {
    this.inbox = inbox;
    this.consents = consents;
    this.photos = photos;
    this.kinds = kinds;
  }

  @Override
  @Transactional
  public boolean post(InboxPost post) {
    if (post.kind().category() == NotifyCategory.MARKETING
        && !consents.marketingGranted(post.userId())) {
      return false;
    }
    if (!kinds.enabled(post.userId(), post.kind())) {
      return false;
    }
    inbox.insert(
        Ids.newUuidV7(), post.userId(), post.kind(), post.title(), post.body(), post.deepLink());
    return true;
  }

  /** Mirrors a queued template into the inbox. Called after the enqueue consent check passed. */
  @Transactional
  void postFromTemplate(long userId, TemplateKey key, String locale, Map<String, String> vars) {
    TemplateCatalog.Rendered text = TemplateCatalog.render(key, locale, vars);
    post(
        new InboxPost(
            userId,
            InboxLinks.kindFor(key),
            text.title(),
            text.body(),
            InboxLinks.deepLink(key, vars)));
  }

  public Page page(long userId, UUID before, int limit) {
    int size = clamp(limit);
    List<Item> items = inbox.page(userId, before, size + 1);
    UUID next = items.size() > size ? items.get(size - 1).id() : null;
    List<Item> shown = items.size() > size ? items.subList(0, size) : items;
    return new Page(
        shown.stream().map(this::withDealFields).toList(), inbox.unreadCount(userId), next);
  }

  /** Wishlist deal rows show the product photo and the discount rate taken from their link. */
  private Item withDealFields(Item item) {
    if (item.kind() != InboxKind.DEAL) {
      return item;
    }
    Optional<UUID> product = InboxDealLink.productId(item.deepLink());
    if (product.isEmpty()) {
      return item;
    }
    String photo = photos.firstPhoto(product.get()).orElse(null);
    return new Item(
        item.id(),
        item.kind(),
        item.category(),
        item.title(),
        item.body(),
        item.deepLink(),
        item.createdAt(),
        item.read(),
        photo,
        InboxDealLink.discount(item.deepLink()));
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
