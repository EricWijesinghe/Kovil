package com.kovil.settlement.api;

import com.kovil.settlement.api.SettlementDtos.FeeNoticeView;
import java.util.List;

/** Scheduled commission rate changes visible to sellers (S-34). Read through this port only. */
public interface SellerFeeNoticeQuery {

  /** Changes whose effective date is still ahead, soonest first. */
  List<FeeNoticeView> upcoming();
}
