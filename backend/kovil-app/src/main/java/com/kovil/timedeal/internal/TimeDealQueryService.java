package com.kovil.timedeal.internal;

import com.kovil.timedeal.api.TimeDealDtos.DealView;
import com.kovil.timedeal.api.TimeDealDtos.ItemView;
import com.kovil.timedeal.internal.TimeDealRepository.DealRow;
import com.kovil.timedeal.internal.TimeDealRepository.ItemRow;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read side: live and upcoming deals with their items, stamped with server time for countdowns. */
@Service
public class TimeDealQueryService {

  private final TimeDealRepository repo;
  private final Clock clock;

  public TimeDealQueryService(TimeDealRepository repo, Clock clock) {
    this.repo = repo;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<DealView> upcoming() {
    List<DealRow> deals = repo.upcoming(clock.instant());
    if (deals.isEmpty()) {
      return List.of();
    }
    Map<Long, List<ItemView>> items =
        repo.itemsOf(deals.stream().map(DealRow::id).toList()).stream()
            .collect(
                Collectors.groupingBy(
                    ItemRow::dealId,
                    Collectors.mapping(TimeDealQueryService::toItem, Collectors.toList())));
    return deals.stream()
        .map(
            d ->
                new DealView(
                    d.publicId(),
                    d.title(),
                    d.status(),
                    d.startsAt(),
                    d.endsAt(),
                    clock.instant(),
                    items.getOrDefault(d.id(), List.of())))
        .toList();
  }

  private static ItemView toItem(ItemRow r) {
    return new ItemView(
        r.skuPublicId(),
        r.productTitle(),
        r.regularPriceKrw(),
        r.dealPriceKrw(),
        r.stockCap(),
        r.remaining(),
        r.perUserLimit());
  }
}
