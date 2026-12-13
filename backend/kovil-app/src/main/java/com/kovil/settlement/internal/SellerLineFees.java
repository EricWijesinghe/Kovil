package com.kovil.settlement.internal;

import com.kovil.settlement.internal.FeeCalculator.CommissionBase;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Fee quote for one seller order (plan 2.9). Sale amount = items + the seller's buyer-paid
 * shipping, before coupon and points (Kovil funds those). Items are charged at their category's
 * commission policy; shipping has no category, so it joins the largest item bucket (first on a
 * tie). The payment fee applies to the whole sale amount at the payment method's rate.
 */
final class SellerLineFees {

  /** Items of one seller order whose category resolved to this commission policy. */
  record PolicyAmount(FeePolicy policy, long amountKrw) {}

  /**
   * snapshot is what seller_settlement stores: the shipping bucket's policy id and commission rate,
   * and the payment fee rate actually charged.
   */
  record Quote(FeePolicy snapshot, FeeSplit split) {}

  private SellerLineFees() {}

  static Quote quote(List<PolicyAmount> items, long subtotalKrw, long shippingKrw, int pgFeeBp) {
    if (shippingKrw < 0) {
      throw new IllegalArgumentException("negative shipping");
    }
    Map<UUID, PolicyAmount> byPolicy = mergeByPolicy(items);
    long itemsKrw = byPolicy.values().stream().mapToLong(PolicyAmount::amountKrw).sum();
    if (byPolicy.isEmpty() || itemsKrw != subtotalKrw) {
      // Fail loudly: settling a line whose items do not add up would misstate the payable.
      throw new IllegalStateException("order lines do not add up to the seller subtotal");
    }
    PolicyAmount largest = largest(byPolicy.values());
    List<CommissionBase> bases = new ArrayList<>();
    for (PolicyAmount bucket : byPolicy.values()) {
      boolean carriesShipping = bucket.policy().id().equals(largest.policy().id());
      long base =
          carriesShipping ? Math.addExact(bucket.amountKrw(), shippingKrw) : bucket.amountKrw();
      bases.add(new CommissionBase(base, bucket.policy().rateBp()));
    }
    FeePolicy snapshot = new FeePolicy(largest.policy().id(), largest.policy().rateBp(), pgFeeBp);
    return new Quote(snapshot, FeeCalculator.split(bases, pgFeeBp));
  }

  private static Map<UUID, PolicyAmount> mergeByPolicy(List<PolicyAmount> items) {
    Map<UUID, PolicyAmount> merged = new LinkedHashMap<>();
    for (PolicyAmount item : items) {
      merged.merge(
          item.policy().id(),
          item,
          (a, b) -> new PolicyAmount(a.policy(), Math.addExact(a.amountKrw(), b.amountKrw())));
    }
    return merged;
  }

  private static PolicyAmount largest(Iterable<PolicyAmount> buckets) {
    PolicyAmount best = null;
    for (PolicyAmount bucket : buckets) {
      if (best == null || bucket.amountKrw() > best.amountKrw()) {
        best = bucket;
      }
    }
    return best;
  }
}
