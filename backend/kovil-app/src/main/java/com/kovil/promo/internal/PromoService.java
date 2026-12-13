package com.kovil.promo.internal;

import com.kovil.promo.api.PromoApi;
import com.kovil.promo.api.PromoDtos.StoreCoupon;
import com.kovil.promo.api.PromoDtos.WalletCoupon;
import com.kovil.promo.api.PromoEvents.CouponExpired;
import com.kovil.promo.api.PromoEvents.CouponIssued;
import com.kovil.promo.internal.PromoRepository.ExpiredWallet;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.system.SettingsService;
import com.kovil.system.api.BenefitKeys;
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

  /** Sold-out returns give an ended coupon this long a fresh window (c-order-soldout). */
  static final String STACKING_SETTING = "coupon.stacking_mode";

  static final String ALLOW_DUPLICATES = "ALLOW_DUPLICATES";

  /** Wallet list cap; soonest-expiring first, so a capped list still shows what expires next. */
  static final int WALLET_LIMIT = 200;

  /** Expired wallets notified per sweep; the rest wait for the next tick. */
  static final int EXPIRY_BATCH = 500;

  private final PromoRepository repo;
  private final ApplicationEventPublisher events;
  private final Clock clock;
  private final SettingsService settings;

  PromoService(
      PromoRepository repo,
      ApplicationEventPublisher events,
      Clock clock,
      SettingsService settings) {
    this.repo = repo;
    this.events = events;
    this.clock = clock;
    this.settings = settings;
  }

  @Transactional(readOnly = true)
  public List<WalletCoupon> wallet(long userId) {
    Instant now = clock.instant();
    Map<UUID, Long> redeemed = repo.committedRedemptions(userId);
    return repo.walletCoupons(userId, WALLET_LIMIT).stream()
        .map(this::withPolicy)
        .map(c -> toWallet(c, walletStatus(c, redeemed.getOrDefault(c.id(), 0L), now)))
        .toList();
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
    if (!claimable(coupon, clock.instant())) {
      throw invalid();
    }
    return grant(coupon, userId);
  }

  /**
   * Claims a CLAIM-mode seller coupon from the store page. Idempotent: a coupon the user already
   * holds is returned as-is, and the per-user limit is enforced when the coupon is applied.
   */
  @Transactional
  public WalletCoupon claimById(long userId, UUID couponId) {
    CouponRow coupon = repo.findById(couponId).orElseThrow(PromoService::invalid);
    if (!claimable(coupon, clock.instant())) {
      throw invalid();
    }
    return grant(coupon, userId);
  }

  /** Puts every live FOLLOW-mode seller coupon into the wallet. Held ones are kept. */
  @Override
  @Transactional
  public void issueFollowCoupons(long userId, long sellerUserId) {
    Instant now = clock.instant();
    repo.liveForSeller(sellerUserId, now).stream()
        .filter(c -> "FOLLOW".equals(c.issuanceMode()) && c.issuanceOpen())
        .forEach(c -> grant(c, userId));
  }

  /** Store page: seller coupons a buyer can still claim or receive by following. */
  @Transactional(readOnly = true)
  public List<StoreCoupon> storeCoupons(long sellerUserId) {
    return repo.liveForSeller(sellerUserId, clock.instant()).stream()
        .filter(c -> c.issuanceOpen() && !"DISTRIBUTION".equals(c.issuanceMode()))
        .map(PromoService::toStore)
        .toList();
  }

  /**
   * Emits {@link CouponExpired} once per unused wallet coupon whose window has ended. Returns the
   * number of events published. Does not send anything itself.
   */
  @Transactional
  public int sweepExpired(Instant now) {
    List<ExpiredWallet> expired = repo.claimExpiredWallets(now, EXPIRY_BATCH);
    expired.forEach(e -> events.publishEvent(new CouponExpired(e.couponId(), e.userId())));
    return expired.size();
  }

  private WalletCoupon grant(CouponRow coupon, long userId) {
    if (repo.insertWallet(coupon.id(), userId)) {
      events.publishEvent(new CouponIssued(coupon.id(), userId));
    }
    return toWallet(coupon);
  }

  /** A CLAIM-mode coupon that is open for new issuance and inside its window. */
  private static boolean claimable(CouponRow coupon, Instant now) {
    return "CLAIM".equals(coupon.issuanceMode()) && coupon.issuanceOpen() && isLive(coupon, now);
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
            .map(this::withPolicy)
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
  @Transactional(readOnly = true)
  public List<UUID> reservedCouponIds(UUID orderId) {
    return repo.reservedCouponIds(orderId);
  }

  @Override
  @Transactional
  public void commit(UUID orderId) {
    repo.commitRedemptions(orderId);
  }

  @Override
  @Transactional
  public void extendForSoldOut(UUID orderId) {
    repo.extendWalletsForOrder(orderId, clock.instant());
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
    List<CouponRow> rows =
        repo.walletCouponsFor(buyerId, ids, lock).stream().map(this::withPolicy).toList();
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
    requireStacking(rows, ALLOW_DUPLICATES.equals(settings.resolveText(STACKING_SETTING)));
    return rows;
  }

  /** First-purchase terms follow the benefits policy settings, read on every apply. */
  private CouponRow withPolicy(CouponRow coupon) {
    if (!STYLE_SURVEY_COUPON_ID.equals(coupon.id())) {
      return coupon;
    }
    return coupon.withTerms(
        (int) settings.resolveLong(BenefitKeys.FIRST_PURCHASE_RATE),
        settings.resolveLong(BenefitKeys.FIRST_PURCHASE_MAX),
        settings.resolveLong(BenefitKeys.FIRST_PURCHASE_MIN));
  }

  /** One platform and one seller coupon per order, unless staff allowed duplicates by setting. */
  static void requireStacking(List<CouponRow> rows, boolean allowDuplicates) {
    if (allowDuplicates) {
      return;
    }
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

  static StoreCoupon toStore(CouponRow c) {
    return new StoreCoupon(
        c.id(),
        c.name(),
        c.kind(),
        c.valueKrw(),
        c.percent(),
        c.capKrw(),
        c.minSpendKrw(),
        c.endsAt(),
        c.issuanceMode());
  }

  /**
   * Buyer-facing state: USED once the per-user allowance is spent, EXPIRED after the end, else the
   * coupon status.
   */
  static String walletStatus(CouponRow c, long redeemed, Instant now) {
    if (redeemed >= c.perUserLimit()) {
      return "USED";
    }
    if (!c.endsAt().isAfter(now)) {
      return "EXPIRED";
    }
    return c.status();
  }

  static WalletCoupon toWallet(CouponRow c) {
    return toWallet(c, c.status());
  }

  static WalletCoupon toWallet(CouponRow c, String status) {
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
