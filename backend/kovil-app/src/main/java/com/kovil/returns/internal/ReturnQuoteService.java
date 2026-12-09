package com.kovil.returns.internal;

import com.kovil.loyalty.api.LoyaltyApi;
import com.kovil.loyalty.api.LoyaltyApi.PointsReversal;
import com.kovil.payment.api.PaymentApi;
import com.kovil.returns.api.ReturnQuoteView;
import com.kovil.returns.api.ReturnQuoteView.CouponQuote;
import com.kovil.returns.api.ReturnQuoteView.LineQuote;
import com.kovil.returns.api.ReturnQuoteView.PointsQuote;
import com.kovil.returns.api.ReturnQuoteView.SellerSplit;
import com.kovil.returns.api.ReturnReason;
import com.kovil.returns.internal.RefundCalculator.Coupon;
import com.kovil.returns.internal.RefundCalculator.Returned;
import com.kovil.returns.internal.RefundCalculator.Step;
import com.kovil.returns.internal.ReturnQuoteRepository.CommittedCoupon;
import com.kovil.returns.internal.ReturnQuoteRepository.LineQty;
import com.kovil.returns.internal.ReturnQuoteRepository.OrderLine;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Single source of truth for return money: the buyer's quote and the refund at completion both run
 * through {@link RefundCalculator#step}. Buyer-paid return shipping is deducted from the refund.
 */
@Service
public class ReturnQuoteService {

  /** Sentinel seller for quotes that span sellers: no seller-funded split is needed there. */
  static final long NO_SELLER = -1L;

  private static final String POINTS_ID = "POINTS";

  private final ReturnQuoteRepository repo;
  private final LoyaltyApi loyalty;
  private final PaymentApi payments;

  ReturnQuoteService(ReturnQuoteRepository repo, LoyaltyApi loyalty, PaymentApi payments) {
    this.repo = repo;
    this.loyalty = loyalty;
    this.payments = payments;
  }

  public record RequestedLine(UUID lineId, int qty) {}

  /** The step to refund, and whether this return closes the line (for time-deal release). */
  record Settled(Step step, boolean lineFullyReturned) {}

  private record Facts(
      List<OrderLine> lines, Map<UUID, Integer> done, List<Coupon> coupons, List<Returned> prior) {}

  @Transactional(readOnly = true)
  public ReturnQuoteView quote(long buyerId, UUID orderId, List<RequestedLine> requested) {
    return quote(buyerId, orderId, requested, null);
  }

  /** The reason decides who pays return shipping; the refund is the same amount completion pays. */
  @Transactional(readOnly = true)
  public ReturnQuoteView quote(
      long buyerId, UUID orderId, List<RequestedLine> requested, ReturnReason reason) {
    if (!repo.ownsOrder(buyerId, orderId)) {
      throw ReturnErrors.notFound();
    }
    if (requested.isEmpty()) {
      throw ReturnErrors.invalid("lines is required");
    }
    Facts facts = facts(orderId, null);
    List<Returned> asked = requestedReturns(facts, requested);
    Step step = RefundCalculator.step(facts.coupons(), facts.prior(), asked, NO_SELLER);
    PointsReversal points = loyalty.previewReversal(buyerId, orderId, step.grossKrw());
    long shipping =
        RefundCalculator.buyerShippingKrw(reason, RefundCalculator.RETURN_SHIPPING_FEE_KRW);
    return new ReturnQuoteView(
        orderId,
        lineQuotes(facts, requested),
        step.grossKrw(),
        couponQuotes(step),
        step.recoveryKrw(),
        step.absorbedKrw(),
        new PointsQuote(points.earnClawbackKrw(), points.spendRestoreKrw()),
        shipping,
        RefundCalculator.refundAfterShipping(step.refundKrw(), reason),
        payments.refundAccountRequired(orderId));
  }

  /** Completion of one return. The row itself is excluded from the prior returned set. */
  Settled settle(UUID orderId, UUID returnId, UUID lineId, int qty, long sellerId) {
    Facts facts = facts(orderId, returnId);
    List<RequestedLine> one = List.of(new RequestedLine(lineId, qty));
    List<Returned> asked = requestedReturns(facts, one);
    Step step = RefundCalculator.step(facts.coupons(), facts.prior(), asked, sellerId);
    OrderLine line =
        facts.lines().stream().filter(l -> l.id().equals(lineId)).findFirst().orElseThrow();
    boolean full = facts.done().getOrDefault(lineId, 0) + qty == line.qty();
    return new Settled(step, full);
  }

  /** Parses {@code lines=<lineId>:<qty>,...}. Anything else is a 422, never a guess. */
  public static List<RequestedLine> parseLines(String raw) {
    List<RequestedLine> out = new ArrayList<>();
    for (String part : raw.split(",")) {
      String[] pair = part.split(":", -1);
      if (pair.length != 2) {
        throw ReturnErrors.invalid("lines must be lineId:qty pairs");
      }
      try {
        out.add(
            new RequestedLine(UUID.fromString(pair[0].trim()), Integer.parseInt(pair[1].trim())));
      } catch (IllegalArgumentException ex) {
        throw ReturnErrors.invalid("lines has a malformed id or qty");
      }
    }
    return List.copyOf(out);
  }

  /**
   * Cancel of every open line, split per seller order with the same step as a partial return. Sums
   * to captured minus refunded when no clawback is floored.
   */
  List<SellerSplit> cancelSplits(UUID orderId) {
    Facts facts = facts(orderId, null);
    Map<UUID, List<RequestedLine>> open = new LinkedHashMap<>();
    Map<UUID, Long> sellerOf = new HashMap<>();
    for (OrderLine line : facts.lines()) {
      int left = line.qty() - facts.done().getOrDefault(line.id(), 0);
      if (left > 0) {
        open.computeIfAbsent(line.sellerOrderId(), k -> new ArrayList<>())
            .add(new RequestedLine(line.id(), left));
        sellerOf.put(line.sellerOrderId(), line.sellerId());
      }
    }
    List<Returned> prior = new ArrayList<>(facts.prior());
    List<SellerSplit> out = new ArrayList<>();
    for (Map.Entry<UUID, List<RequestedLine>> group : open.entrySet()) {
      List<Returned> asked = requestedReturns(facts, group.getValue());
      Step step =
          RefundCalculator.step(facts.coupons(), prior, asked, sellerOf.get(group.getKey()));
      prior.addAll(asked);
      out.add(
          new SellerSplit(
              group.getKey(),
              step.grossKrw(),
              step.refundKrw(),
              step.recoveryKrw(),
              step.sellerRecoveryKrw()));
    }
    return List.copyOf(out);
  }

  private Facts facts(UUID orderId, UUID excludeReturnId) {
    List<OrderLine> lines = repo.orderLines(orderId);
    Map<UUID, Integer> done = new HashMap<>();
    for (LineQty q : repo.completedReturnQty(orderId, excludeReturnId)) {
      done.put(q.lineId(), q.qty());
    }
    List<Returned> prior = new ArrayList<>();
    for (OrderLine line : lines) {
      int n = done.getOrDefault(line.id(), 0);
      if (n > 0) {
        prior.add(new Returned(line.sellerId(), line.unitPriceKrw() * n));
      }
    }
    List<Coupon> coupons = new ArrayList<>();
    for (CommittedCoupon c : repo.committedCoupons(orderId)) {
      coupons.add(coupon(c, lines));
    }
    // Points are a platform-funded discount with no minimum spend: the buyer keeps their pro-rata
    // share as cash-free recovery and gets that share back as points (LoyaltyReversals).
    long points = repo.pointsKrw(orderId);
    if (points > 0) {
      long items = 0L;
      for (OrderLine line : lines) {
        items += line.unitPriceKrw() * line.qty();
      }
      coupons.add(new Coupon(POINTS_ID, true, NO_SELLER, 0L, points, items));
    }
    return new Facts(lines, done, List.copyOf(coupons), List.copyOf(prior));
  }

  private static Coupon coupon(CommittedCoupon c, List<OrderLine> lines) {
    boolean platform = "PLATFORM".equals(c.funding());
    long eligible = 0L;
    for (OrderLine line : lines) {
      if (platform || line.sellerId() == c.sellerId()) {
        eligible += line.unitPriceKrw() * line.qty();
      }
    }
    return new Coupon(
        c.couponId(), platform, c.sellerId(), c.minSpendKrw(), c.discountKrw(), eligible);
  }

  private static List<Returned> requestedReturns(Facts facts, List<RequestedLine> requested) {
    Map<UUID, OrderLine> byId = new HashMap<>();
    facts.lines().forEach(l -> byId.put(l.id(), l));
    Set<UUID> seen = new HashSet<>();
    List<Returned> out = new ArrayList<>();
    for (RequestedLine r : requested) {
      OrderLine line = byId.get(r.lineId());
      if (line == null) {
        throw ReturnErrors.notFound();
      }
      if (!seen.add(r.lineId())) {
        throw ReturnErrors.invalid("duplicate line");
      }
      int returnable = line.qty() - facts.done().getOrDefault(r.lineId(), 0);
      if (r.qty() < 1 || r.qty() > returnable) {
        throw ReturnErrors.invalid("qty exceeds returnable quantity");
      }
      out.add(new Returned(line.sellerId(), line.unitPriceKrw() * r.qty()));
    }
    return out;
  }

  private static List<LineQuote> lineQuotes(Facts facts, List<RequestedLine> requested) {
    Map<UUID, OrderLine> byId = new HashMap<>();
    facts.lines().forEach(l -> byId.put(l.id(), l));
    return requested.stream()
        .map(
            r -> {
              OrderLine line = byId.get(r.lineId());
              return new LineQuote(
                  r.lineId(), r.qty(), line.unitPriceKrw(), line.unitPriceKrw() * r.qty());
            })
        .toList();
  }

  private static List<CouponQuote> couponQuotes(Step step) {
    return step.coupons().stream()
        .map(
            c ->
                new CouponQuote(
                    c.couponId(),
                    c.platformFunded() ? "PLATFORM" : "SELLER",
                    c.recoveredKrw(),
                    c.withdrawn()))
        .toList();
  }
}
