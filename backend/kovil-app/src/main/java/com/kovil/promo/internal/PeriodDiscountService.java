package com.kovil.promo.internal;

import static com.kovil.promo.internal.PeriodDiscount.ACTIVE;
import static com.kovil.promo.internal.PeriodDiscount.CANCELLED;
import static com.kovil.promo.internal.PeriodDiscount.ENDED;
import static com.kovil.promo.internal.PeriodDiscount.SCHEDULED;

import com.kovil.catalog.api.ProductPricingApi;
import com.kovil.catalog.api.ProductPricingApi.ProductPrice;
import com.kovil.promo.api.PeriodDiscountDtos.CreateRequest;
import com.kovil.promo.api.PeriodDiscountDtos.View;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seller period discounts. The discount rewrites the product price while ACTIVE and restores the
 * pre-discount price and compare-at when it closes. One open discount per product.
 */
@Service
public class PeriodDiscountService {

  static final int SWEEP_BATCH = 100;

  private final PeriodDiscountRepository repo;
  private final ProductPricingApi pricing;
  private final Clock clock;

  public PeriodDiscountService(
      PeriodDiscountRepository repo, ProductPricingApi pricing, Clock clock) {
    this.repo = repo;
    this.pricing = pricing;
    this.clock = clock;
  }

  @Transactional
  public View create(long sellerUserId, UUID productId, CreateRequest request) {
    Instant now = clock.instant();
    PeriodDiscountRules.validate(request.percent(), request.startsAt(), request.endsAt(), now);
    ProductPrice price = pricing.priceOf(sellerUserId, productId);
    if (repo.findOpenForProduct(productId).isPresent()) {
      throw new ApiException(
          HttpStatus.CONFLICT, ErrorCode.PERIOD_DISCOUNT_OVERLAP, "Product already has a discount");
    }
    PeriodDiscount discount =
        new PeriodDiscount(
            Ids.newUuidV7(),
            productId,
            sellerUserId,
            request.percent(),
            price.priceKrw(),
            price.compareAtKrw(),
            request.startsAt(),
            request.endsAt(),
            SCHEDULED);
    repo.insert(discount);
    pricing.setPriceLocked(productId, true);
    if (PeriodDiscountRules.startsBy(discount, now)) {
      discount = apply(discount);
    }
    return view(discount);
  }

  @Transactional(readOnly = true)
  public List<View> list(long sellerUserId, UUID productId) {
    pricing.priceOf(sellerUserId, productId);
    return repo.listForProduct(productId, sellerUserId).stream().map(this::view).toList();
  }

  /**
   * Ends a discount now: an ACTIVE one restores the price, a SCHEDULED one never applies. The
   * discount must belong to the product in the path, so one product's URL cannot end another's.
   */
  @Transactional
  public View cancel(long sellerUserId, UUID productId, UUID discountId) {
    PeriodDiscount discount =
        repo.findOwned(discountId, sellerUserId)
            .filter(d -> d.productPublicId().equals(productId))
            .orElseThrow(PeriodDiscountRules::notFound);
    if (!discount.isOpen()) {
      return view(discount);
    }
    return view(close(discount, CANCELLED));
  }

  /** Scheduler entry point: starts due discounts and ends expired ones. Returns rows touched. */
  @Transactional
  public int sweep(Instant now) {
    List<PeriodDiscount> due = repo.lockDue(now, SWEEP_BATCH);
    for (PeriodDiscount discount : due) {
      if (PeriodDiscountRules.endsBy(discount, now)) {
        close(discount, ENDED);
      } else {
        apply(discount);
      }
    }
    return due.size();
  }

  private PeriodDiscount apply(PeriodDiscount discount) {
    long discounted =
        PeriodDiscountRules.discountedPrice(discount.prePriceKrw(), discount.percent());
    // Compare-at is the pre-discount price, so the list shows a strike-through.
    pricing.applyPrice(discount.productPublicId(), discounted, discount.prePriceKrw());
    PeriodDiscount next = discount.withStatus(ACTIVE);
    repo.setStatus(next.id(), ACTIVE);
    return next;
  }

  private PeriodDiscount close(PeriodDiscount discount, String terminal) {
    if (ACTIVE.equals(discount.status())) {
      pricing.applyPrice(
          discount.productPublicId(), discount.prePriceKrw(), discount.priorCompareAtKrw());
    }
    pricing.setPriceLocked(discount.productPublicId(), false);
    PeriodDiscount next = discount.withStatus(terminal);
    repo.setStatus(next.id(), terminal);
    return next;
  }

  private View view(PeriodDiscount discount) {
    return new View(
        discount.id(),
        discount.productPublicId(),
        discount.percent(),
        discount.prePriceKrw(),
        PeriodDiscountRules.discountedPrice(discount.prePriceKrw(), discount.percent()),
        discount.startsAt(),
        discount.endsAt(),
        discount.status());
  }
}
