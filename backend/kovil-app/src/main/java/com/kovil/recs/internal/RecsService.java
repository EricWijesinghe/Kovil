package com.kovil.recs.internal;

import com.kovil.recs.api.RecsDtos.RelatedItem;
import com.kovil.recs.api.RecsDtos.RelatedList;
import com.kovil.recs.internal.RelatedRanker.Pair;
import com.kovil.recs.internal.RelatedRanker.Pick;
import com.kovil.recs.internal.RelatedRanker.Product;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Related-products reads and the nightly rebuild of product_related. */
@Service
public class RecsService {

  static final String DEFAULT_LANG = "ko";

  /** Co-view and co-purchase look-back window. */
  static final Duration WINDOW = Duration.ofDays(30);

  private final RecsRepository repo;
  private final Clock clock;

  RecsService(RecsRepository repo, Clock clock) {
    this.repo = repo;
    this.clock = clock;
  }

  /** Stored picks; falls back to same-category bestsellers until the nightly batch has run. */
  @Transactional(readOnly = true)
  public RelatedList related(UUID publicId, String lang) {
    String locale = lang == null || lang.isBlank() ? DEFAULT_LANG : lang;
    long productId = repo.liveProductId(publicId).orElseThrow(RecsService::notFound);
    List<RelatedItem> stored = repo.storedRelated(productId, locale, RelatedRanker.LIMIT);
    List<RelatedItem> items =
        stored.isEmpty()
            ? repo.categoryBestsellers(productId, locale, RelatedRanker.LIMIT)
            : stored;
    return new RelatedList(items);
  }

  /**
   * Rebuilds product_related for every LIVE product in one transaction. Returns products ranked.
   */
  @Transactional
  public int rebuild() {
    Instant since = clock.instant().minus(WINDOW);
    List<Pair> coView = repo.coViewPairs(since);
    List<Pair> coBuy = repo.coPurchasePairs(since);
    List<Product> live = repo.liveProducts(since);
    Map<Long, List<Pick>> ranked = RelatedRanker.rank(coView, coBuy, live, RelatedRanker.LIMIT);
    repo.clearRelated();
    ranked.forEach(repo::replaceRelated);
    return ranked.size();
  }

  private static ApiException notFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found");
  }
}
