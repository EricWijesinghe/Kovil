package com.kovil.timedeal.internal;

import com.kovil.catalog.api.CatalogSkuApi;
import com.kovil.catalog.api.SkuSnapshot;
import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.timedeal.api.TimeDealDtos.AddItemRequest;
import com.kovil.timedeal.api.TimeDealDtos.CreateDealRequest;
import com.kovil.timedeal.internal.TimeDealRepository.DealWindow;
import java.time.Clock;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Staff curation of deals: create a slot, add SKUs at a deal price, cancel while it is open. */
@Service
public class TimeDealAdminService {

  private static final int MAX_TITLE = 120;

  private final TimeDealRepository repo;
  private final CatalogSkuApi catalog;
  private final Clock clock;

  public TimeDealAdminService(TimeDealRepository repo, CatalogSkuApi catalog, Clock clock) {
    this.repo = repo;
    this.catalog = catalog;
    this.clock = clock;
  }

  @Transactional
  public UUID createDeal(Actor actor, CreateDealRequest req) {
    if (req.title() == null || req.title().isBlank() || req.title().length() > MAX_TITLE) {
      throw invalid("title must be 1-120 characters");
    }
    if (req.startsAt() == null || req.endsAt() == null || !req.endsAt().isAfter(req.startsAt())) {
      throw invalid("endsAt must be after startsAt");
    }
    if (!req.endsAt().isAfter(clock.instant())) {
      throw invalid("endsAt must be in the future");
    }
    UUID id = Ids.newUuidV7();
    repo.insertDeal(id, req.title().strip(), req.startsAt(), req.endsAt(), actor.userId());
    return id;
  }

  /** Adds a SKU at a deal price below its regular price. Duplicate SKUs in one deal are 422. */
  @Transactional
  public void addItem(UUID dealId, AddItemRequest req) {
    DealWindow deal = openDeal(dealId);
    SkuSnapshot sku =
        catalog
            .findByPublicId(req.skuPublicId())
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "SKU not found"));
    if (req.dealPriceKrw() <= 0 || req.dealPriceKrw() >= sku.priceKrw()) {
      throw invalid("dealPriceKrw must be above 0 and below the regular price");
    }
    if (req.stockCap() <= 0 || req.perUserLimit() <= 0) {
      throw invalid("stockCap and perUserLimit must be positive");
    }
    try {
      repo.insertItem(
          deal.id(), sku.skuId(), req.dealPriceKrw(), req.stockCap(), req.perUserLimit());
    } catch (DuplicateKeyException duplicate) {
      throw invalid("SKU is already in this deal");
    }
  }

  @Transactional
  public void cancel(UUID dealId) {
    openDeal(dealId);
    repo.cancel(dealId);
  }

  /** Deals can be changed only before they end; a missing deal is 404. */
  private DealWindow openDeal(UUID dealId) {
    DealWindow deal =
        repo.window(dealId)
            .orElseThrow(
                () ->
                    new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Deal not found"));
    if (!"SCHEDULED".equals(deal.status()) || !deal.endsAt().isAfter(clock.instant())) {
      throw new ApiException(
          HttpStatus.CONFLICT, ErrorCode.TIME_DEAL_CLOSED, "Deal is cancelled or has ended");
    }
    return deal;
  }

  private static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, detail);
  }
}
