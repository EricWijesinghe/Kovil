package com.kovil.recent.internal;

import com.kovil.recent.api.RecentDtos.RecentCard;
import com.kovil.recent.api.RecentDtos.RecentList;
import com.kovil.recent.api.RecentDtos.RecentMerge;
import com.kovil.recent.api.RecentDtos.RecentMergeItem;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Recently viewed products: one row per (user, product), newest first, capped at {@link
 * #MAX_ITEMS}.
 */
@Service
public class RecentService {

  static final int MAX_ITEMS = 100;
  private static final String DEFAULT_LANG = "en";

  private final RecentRepository recent;

  RecentService(RecentRepository recent) {
    this.recent = recent;
  }

  @Transactional(readOnly = true)
  public RecentList list(long userId, String lang) {
    return new RecentList(recent.listForUser(userId, lang(lang), MAX_ITEMS));
  }

  @Transactional
  public void record(long userId, UUID productId) {
    if (recent.upsertView(userId, productId, Instant.now()) == 0) {
      throw new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Product not found");
    }
    recent.trimTo(userId, MAX_ITEMS);
  }

  /**
   * Folds a guest's local list into the account. Times are clamped to now so they cannot pin an
   * item.
   */
  @Transactional
  public RecentList merge(long userId, RecentMerge merge, String lang) {
    List<RecentMergeItem> items = merge.items() == null ? List.of() : merge.items();
    if (items.size() > MAX_ITEMS) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "At most " + MAX_ITEMS + " items can be merged");
    }
    Instant now = Instant.now();
    for (RecentMergeItem item : items) {
      if (item.productId() == null || item.viewedAt() == null) {
        throw new ApiException(
            HttpStatus.UNPROCESSABLE_CONTENT,
            ErrorCode.VALIDATION_FAILED,
            "productId and viewedAt are required");
      }
      recent.upsertView(
          userId, item.productId(), item.viewedAt().isAfter(now) ? now : item.viewedAt());
    }
    recent.trimTo(userId, MAX_ITEMS);
    return list(userId, lang);
  }

  @Transactional
  public void clear(long userId) {
    recent.deleteAll(userId);
  }

  /**
   * Public: cards for guest-side ids, returned in the caller's order; dead or unknown ids are
   * dropped.
   */
  @Transactional(readOnly = true)
  public RecentList cardsFor(List<UUID> ids, String lang) {
    if (ids.isEmpty()) {
      return new RecentList(List.of());
    }
    Map<UUID, RecentCard> byId =
        recent.cardsByPublicIds(ids, lang(lang)).stream()
            .collect(Collectors.toMap(RecentCard::id, Function.identity(), (a, b) -> a));
    List<RecentCard> ordered = new ArrayList<>();
    for (UUID id : ids) {
      RecentCard card = byId.get(id);
      if (card != null) {
        ordered.add(card);
      }
    }
    return new RecentList(ordered);
  }

  static String lang(String lang) {
    return lang == null || lang.isBlank() ? DEFAULT_LANG : lang;
  }
}
