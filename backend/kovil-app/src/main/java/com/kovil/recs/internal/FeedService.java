package com.kovil.recs.internal;

import com.kovil.recs.api.RecsDtos.FeedItem;
import com.kovil.recs.api.RecsDtos.FeedPage;
import com.kovil.recs.internal.FeedRanker.Candidate;
import com.kovil.recs.internal.FeedRanker.Pick;
import com.kovil.recs.internal.FeedRepository.FeedRow;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.system.SettingsService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Home feed: ranks live products for a viewer (or a guest) and pages the result by offset cursor.
 */
@Service
public class FeedService {

  static final int DEFAULT_LIMIT = 40;
  static final int MAX_LIMIT = 100;
  static final String SOURCE_RANKED = "RANKED";
  static final String SOURCE_EXPLORATION = "EXPLORATION";
  static final String EXPLORE_EVERY_KEY = "catalog.feed_explore_every";

  private final FeedRepository repo;
  private final Clock clock;
  private final SettingsService settings;

  FeedService(FeedRepository repo, Clock clock, SettingsService settings) {
    this.repo = repo;
    this.clock = clock;
    this.settings = settings;
  }

  /**
   * {@code viewer} is null for guests. Cold start (no purchase history) uses popularity and
   * recency.
   */
  @Transactional(readOnly = true)
  public FeedPage home(UUID viewer, String cursor, Integer limit, String lang) {
    int size = limit == null ? DEFAULT_LIMIT : Math.min(Math.max(limit, 1), MAX_LIMIT);
    int offset = parseCursor(cursor);
    Instant now = clock.instant();
    Instant since = now.minus(RecsService.WINDOW);
    Map<Long, Long> affinity = affinity(viewer, since);
    List<Candidate> candidates = repo.candidates(since, affinity, now);
    List<Pick> ranked = FeedRanker.rank(candidates, (int) settings.resolveLong(EXPLORE_EVERY_KEY));
    int from = Math.min(offset, ranked.size());
    int to = Math.min(from + size, ranked.size());
    List<Pick> page = ranked.subList(from, to);
    String next = to < ranked.size() ? String.valueOf(to) : null;
    return new FeedPage(items(page, candidates, lang, now), next);
  }

  private Map<Long, Long> affinity(UUID viewer, Instant since) {
    if (viewer == null) return Map.of();
    return repo.buyerId(viewer).map(id -> repo.categoryAffinity(id, since)).orElse(Map.of());
  }

  private List<FeedItem> items(List<Pick> page, List<Candidate> all, String lang, Instant now) {
    if (page.isEmpty()) return List.of();
    List<Long> ids = page.stream().map(p -> p.candidate().id()).toList();
    Map<Long, FeedRow> rows = new HashMap<>();
    Instant newSince = now.minus(Duration.ofDays((long) FeedRanker.NEW_BOOST_DAYS));
    for (FeedRow row :
        repo.summaries(ids, lang == null ? RecsService.DEFAULT_LANG : lang, newSince)) {
      rows.put(row.id(), row);
    }
    double cap = FeedRanker.popularityCap(all);
    return page.stream()
        .filter(p -> rows.containsKey(p.candidate().id()))
        .map(p -> toItem(p, rows.get(p.candidate().id()), cap))
        .toList();
  }

  private static FeedItem toItem(Pick pick, FeedRow row, double cap) {
    boolean best = pick.candidate().soldQty() > 0 && pick.candidate().soldQty() >= cap;
    String source = pick.exploration() ? SOURCE_EXPLORATION : SOURCE_RANKED;
    return new FeedItem(
        row.publicId(),
        row.title(),
        row.brand(),
        row.priceKrw(),
        row.compareAtKrw(),
        row.thumbnailUrl(),
        row.isNew(),
        best,
        source);
  }

  static int parseCursor(String cursor) {
    if (cursor == null || cursor.isBlank()) return 0;
    try {
      int offset = Integer.parseInt(cursor);
      if (offset < 0) throw new NumberFormatException(cursor);
      return offset;
    } catch (NumberFormatException e) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "Invalid cursor");
    }
  }
}
