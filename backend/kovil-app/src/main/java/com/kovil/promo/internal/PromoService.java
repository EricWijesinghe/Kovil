package com.kovil.promo.internal;

import com.kovil.promo.api.PromoApi;
import com.kovil.promo.api.PromoDtos.WalletCoupon;
import com.kovil.promo.api.PromoEvents.CouponIssued;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Buyer wallet, code claim, and the checkout port (preview, reserve, commit, release). */
@Service
public class PromoService implements PromoApi {

  static final int MAX_COUPONS_PER_ORDER = 2;

  /** Wallet list cap; soonest-expiring first, so a capped list still shows what expires next. */
  static final int WALLET_LIMIT = 200;

  private final PromoRepository repo;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  PromoService(PromoRepository repo, ApplicationEventPublisher events, Clock clock) {
    this.repo = repo;
    this.events = events;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<WalletCoupon> wallet(long userId) {
    return repo.walletCoupons(userId, WALLET_LIMIT).stream().map(PromoService::toWallet).toList();
  }

  @Override
  @Transactional
  public void issueStyleSurveyCoupon(long userId) {
    if (repo.insertWallet(STYLE_SURVEY_COUPON_ID, userId)) {
      events.publishEvent(new CouponIssued(STYLE_SURVEY_COUPON_ID, userId));
    }
  }

  @Transactional
  public WalletCoupon claim(long userId, String rawCode) {
    String code = CouponCodes.normalize(rawCode);
    if (!CouponCodes.isValid(code)) {
      throw invalid();
    }
    CouponRow coupon =
        repo.findByCodeHash(CouponCodes.hash(code)).orElseThrow(PromoService::invalid);
    if (!isLive(coupon, clock.instant())) {
      throw invalid();
    }
    if (repo.insertWallet(coupon.id(), userId)) {
      events.publishEvent(new CouponIssued(coupon.id(), userId));
    }
    return toWallet(coupon);
  }

  @Override
  @Transactional(readOnly = true)
  public long preview(long buyerId, List<UUID> couponIds, List<Line> lines) {
    if (couponIds == null || couponIds.isEmpty()) {
      return 0L;
    }
    List<CouponRow> coupons = validated(buyerId, couponIds, false);
    return DiscountCalculator.discounts(coupons, lines).values().stream()
        .mapToLong(Long::longValue)
        .sum();
  }

  @Override
  @Transactional(readOnly = true)
  public Best bestCombination(long buyerId, List<Line> lines) {
    Instant now = clock.instant();
    // shortcut: one usage-count query per live coupon (wallet capped), batch it if the cap grows.
    List<CouponRow> usable =
        repo.walletCoupons(buyerId, WALLET_LIMIT).stream()
            .filter(c -> isLive(c, now) && !quotaExhausted(c))
            .filter(c -> repo.usageCount(c.id(), buyerId) < c.perUserLimit())
            .toList();
    return CouponPicker.best(usable, lines);
  }

  @Override
  @Transactional
  public long reserve(UUID orderId, long buyerId, List<UUID> couponIds, List<Line> lines) {
    if (couponIds == null || couponIds.isEmpty()) {
      return 0L;
    }
    List<CouponRow> coupons = validated(buyerId, couponIds, true);
    Map<UUID, Long> amounts = DiscountCalculator.discounts(coupons, lines);
    long total = 0L;
    for (Map.Entry<UUID, Long> entry : amounts.entrySet()) {
      repo.insertRedemption(entry.getKey(), buyerId, orderId, entry.getValue());
      repo.incrementRedeemed(entry.getKey());
      total += entry.getValue();
    }
    return total;
  }

  @Override
  @Transactional
  public void commit(UUID orderId) {
    repo.commitRedemptions(orderId);
  }

  @Override
  @Transactional
  public void release(UUID orderId) {
    repo.releaseRedemptions(orderId, clock.instant());
  }

  /** Wallet ownership, liveness, quota, per-user limit and stacking. Locks rows when asked. */
  private List<CouponRow> validated(long buyerId, List<UUID> couponIds, boolean lock) {
    List<UUID> ids = couponIds.stream().distinct().toList();
    if (ids.size() > MAX_COUPONS_PER_ORDER || ids.size() != couponIds.size()) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.COUPON_NOT_APPLICABLE,
          "Apply at most one platform and one seller coupon, once each");
    }
    List<CouponRow> rows = repo.walletCouponsFor(buyerId, ids, lock);
    if (rows.size() != ids.size()) {
      throw invalid();
    }
    Instant now = clock.instant();
    for (CouponRow coupon : rows) {
      if (!isLive(coupon, now) || quotaExhausted(coupon)) {
        throw invalid();
      }
      if (repo.usageCount(coupon.id(), buyerId) >= coupon.perUserLimit()) {
        throw invalid();
      }
    }
    requireStacking(rows);
    return rows;
  }

  private static void requireStacking(List<CouponRow> rows) {
    long platform = rows.stream().filter(CouponRow::platformFunded).count();
    if (platform > 1 || rows.size() - platform > 1) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.COUPON_NOT_APPLICABLE,
          "Only one platform coupon and one seller coupon can apply to an order");
    }
  }

  private static boolean isLive(CouponRow coupon, Instant now) {
    return "ACTIVE".equals(coupon.status())
        && !now.isBefore(coupon.startsAt())
        && now.isBefore(coupon.endsAt());
  }

  private static boolean quotaExhausted(CouponRow coupon) {
    return coupon.totalQuota() != null && coupon.redeemedCount() >= coupon.totalQuota();
  }

  static ApiException invalid() {
    return new ApiException(
        HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.COUPON_INVALID, "Coupon is not available");
  }

  static WalletCoupon toWallet(CouponRow c) {
    return new WalletCoupon(
        c.id(),
        c.name(),
        c.funding(),
        c.kind(),
        c.valueKrw(),
        c.percent(),
        c.capKrw(),
        c.minSpendKrw(),
        c.endsAt(),
        c.status());
  }
}
