package com.kovil.ads;

import com.kovil.ads.ServeRepository.ServeRow;
import com.kovil.shared.error.ProblemException;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Impression, click and conversion intake. Every charge is tied to a serve and a dedup key, so a
 * replayed event never bills twice. A budget that cannot cover a charge rolls the event back.
 */
@Service
public class AdEventService {

  /** Outcome of one event. DUPLICATE and IGNORED both answer 202 so clients cannot probe state. */
  public enum Outcome {
    RECORDED,
    DUPLICATE,
    IGNORED
  }

  static final Duration CONVERSION_WINDOW = Duration.ofDays(7);
  static final String BUDGET_EXHAUSTED = "BUDGET_EXHAUSTED";

  private final ServeRepository repository;

  public AdEventService(ServeRepository repository) {
    this.repository = repository;
  }

  /** Impressions bill fixed slots; clicks bill auctioned slots at the clearing price. */
  @Transactional
  public Outcome record(UUID serveId, String kind) {
    ServeRow serve = requireServe(serveId);
    boolean clickKind = "CLICK".equals(kind);
    if (!"IMPRESSION".equals(kind) && !clickKind) {
      return Outcome.IGNORED;
    }
    if (clickKind != serve.placement().auctioned()) {
      return Outcome.IGNORED;
    }
    if (!repository.insertEvent(serveId, kind)) {
      return Outcome.DUPLICATE;
    }
    chargeOrFail(serve.campaignId(), serve.priceKrw());
    repository.bumpCreativeCounter(serve.creativeId(), clickKind);
    return Outcome.RECORDED;
  }

  /**
   * CPA hook for partner attribution. Pays min(bid, cpa cap) once per conversion_ref, within 7 days
   * of the serve. Other pricing models are ignored.
   */
  @Transactional
  public Outcome attributeConversion(
      UUID serveId, String conversionRef, long amountKrw, Instant now) {
    ServeRow serve = requireServe(serveId);
    if (serve.pricingModel() != AdPricingModel.CPA) {
      return Outcome.IGNORED;
    }
    if (Duration.between(serve.servedAt(), now).compareTo(CONVERSION_WINDOW) > 0) {
      return Outcome.IGNORED;
    }
    if (!repository.insertConversion(serveId, conversionRef, amountKrw)) {
      return Outcome.DUPLICATE;
    }
    chargeOrFail(serve.campaignId(), payout(serve));
    return Outcome.RECORDED;
  }

  /** Bid 0 means no bid was set, so the payout is the cap alone. */
  static long payout(ServeRow serve) {
    long bid = serve.bidKrw();
    Optional<Long> cap = Optional.ofNullable(serve.cpaCapKrw());
    return cap.map(c -> bid > 0 ? Math.min(c, bid) : c).orElse(bid);
  }

  private ServeRow requireServe(UUID serveId) {
    return repository
        .findServe(serveId)
        .orElseThrow(() -> ProblemException.notFound("serve not found"));
  }

  private void chargeOrFail(UUID campaignId, long amountKrw) {
    if (amountKrw > 0 && !repository.charge(campaignId, amountKrw)) {
      throw new ProblemException(
          HttpStatus.CONFLICT, BUDGET_EXHAUSTED, "campaign budget cannot cover this charge");
    }
  }
}
