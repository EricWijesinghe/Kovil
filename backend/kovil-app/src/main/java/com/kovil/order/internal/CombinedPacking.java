package com.kovil.order.internal;

import com.kovil.order.internal.OrderRows.PackingKey;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import org.springframework.http.HttpStatus;

/** Combined packing: one waybill may cover seller groups only when they share buyer and address. */
final class CombinedPacking {

  private CombinedPacking() {}

  static void require(PackingKey group, List<PackingKey> otherGroups) {
    if (!otherGroups.stream().allMatch(group::equals)) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          ErrorCode.ORDER_STATE_CONFLICT,
          "This tracking number is already used for another buyer or address");
    }
  }
}
