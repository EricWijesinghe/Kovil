package com.kovil.ads;

import com.kovil.ads.ServeRepository.Candidate;
import com.kovil.ads.api.AdsDtos.ServeResponse;
import com.kovil.shared.id.Ids;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Picks one creative for a placement: A/B arm, then fixed weighted pick or first-price auction
 * (reserve floor).
 */
@Service
public class ServingService {

  // shortcut: CTR prior fixed at 1% over 1000 pseudo-impressions (07-growth A1.3), upgrade to
  // per-placement priors once click data exists
  static final long PRIOR_CLICKS = 10L;
  static final long PRIOR_IMPRESSIONS = 1000L;
  static final long RESERVE_KRW = 10L;

  private final ServeRepository repository;

  public ServingService(ServeRepository repository) {
    this.repository = repository;
  }

  @Transactional
  public Optional<ServeResponse> serve(
      AdPlacement placement, String locale, String anonId, Instant now) {
    return serve(placement, locale, anonId, now, ThreadLocalRandom.current().nextLong());
  }

  /** Seeded entry point so tests can pin the fixed-slot pick. */
  @Transactional
  public Optional<ServeResponse> serve(
      AdPlacement placement, String locale, String anonId, Instant now, long seed) {
    List<Candidate> live = eligible(repository.findCandidates(placement, locale), now);
    List<Candidate> arm = inAssignedArm(live, placement, anonId);
    Optional<Pick> pick = placement.auctioned() ? auctionPick(arm) : fixedPick(arm, seed);
    return pick.map(
        p -> {
          UUID serveId = Ids.newUuidV7();
          Candidate c = p.candidate();
          repository.insertServe(
              serveId, c.campaignId(), c.creativeId(), placement, c.variant(), p.priceKrw());
          return new ServeResponse(serveId, c.kind(), c.variant(), payloadOf(c));
        });
  }

  /** Budget left and pacing allow spend. Campaigns over their paced amount sit out this request. */
  static List<Candidate> eligible(List<Candidate> rows, Instant now) {
    return rows.stream()
        .filter(
            r ->
                r.spentKrw()
                    < Pacing.allowedSpendKrw(
                        r.budgetKrw(), r.startAt(), r.endAt(), now, "EVEN".equals(r.pacing())))
        .toList();
  }

  /** Sticky A/B: per campaign, the hash picks one variant and only its creatives stay in play. */
  static List<Candidate> inAssignedArm(List<Candidate> rows, AdPlacement placement, String anonId) {
    Map<UUID, List<String>> variants =
        rows.stream()
            .collect(
                Collectors.groupingBy(
                    Candidate::campaignId,
                    Collectors.collectingAndThen(
                        Collectors.mapping(
                            Candidate::variant, Collectors.toCollection(TreeSet::new)),
                        List::copyOf)));
    Function<Candidate, String> chosen =
        c ->
            AbAssigner.assign(
                c.campaignId() + ":" + placement.name(), anonId, variants.get(c.campaignId()));
    return rows.stream().filter(c -> c.variant().equals(chosen.apply(c))).toList();
  }

  /** HTML body of the creative behind a past serve, for the sandboxed usercontent origin. */
  @Transactional(readOnly = true)
  public Optional<String> servedHtml(UUID serveId) {
    return repository.findServedHtml(serveId);
  }

  static Optional<Pick> auctionPick(List<Candidate> rows) {
    List<Selection.Candidate> bids =
        rows.stream()
            .map(
                c ->
                    new Selection.Candidate(
                        c.campaignId(),
                        c.creativeId(),
                        c.variant(),
                        c.bidKrw(),
                        pctr(c.clicks(), c.impressions()),
                        c.weight()))
            .toList();
    return Selection.auction(bids, RESERVE_KRW)
        .map(a -> new Pick(byCreative(rows, a.winner().creativeId()), a.clearingKrw()));
  }

  static Optional<Pick> fixedPick(List<Candidate> rows, long seed) {
    List<Selection.Candidate> weighted =
        rows.stream()
            .map(
                c ->
                    new Selection.Candidate(
                        c.campaignId(), c.creativeId(), c.variant(), c.bidKrw(), 1.0, c.weight()))
            .toList();
    return Selection.pickFixed(weighted, seed)
        .map(
            w -> {
              Candidate c = byCreative(rows, w.creativeId());
              long price = "CPA".equals(c.pricingModel()) ? 0L : c.bidKrw();
              return new Pick(c, price);
            });
  }

  /** Smoothed click-through prediction: (clicks + prior) / (impressions + prior weight). */
  static double pctr(long clicks, long impressions) {
    return (double) (clicks + PRIOR_CLICKS) / (impressions + PRIOR_IMPRESSIONS);
  }

  private static Candidate byCreative(List<Candidate> rows, UUID creativeId) {
    return rows.stream().filter(c -> c.creativeId().equals(creativeId)).findFirst().orElseThrow();
  }

  private static JsonNode payloadOf(Candidate c) {
    return JsonMapper.shared().readTree(c.payload());
  }

  /** Winner plus the price the serve is charged at (impression for FIXED, click for CPC). */
  record Pick(Candidate candidate, long priceKrw) {}
}
