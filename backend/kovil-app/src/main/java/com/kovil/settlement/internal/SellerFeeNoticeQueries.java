package com.kovil.settlement.internal;

import com.kovil.settlement.api.SellerFeeNoticeQuery;
import com.kovil.settlement.api.SettlementDtos.FeeNoticeView;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class SellerFeeNoticeQueries implements SellerFeeNoticeQuery {

  private final FeeNoticeRepository notices;
  private final Clock clock;

  SellerFeeNoticeQueries(FeeNoticeRepository notices, Clock clock) {
    this.notices = notices;
    this.clock = clock;
  }

  @Override
  @Transactional(readOnly = true)
  public List<FeeNoticeView> upcoming() {
    return notices.scheduledAfter(clock.instant());
  }
}
