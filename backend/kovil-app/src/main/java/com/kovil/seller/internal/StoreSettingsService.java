package com.kovil.seller.internal;

import com.kovil.seller.api.SellerShippingFees;
import com.kovil.seller.api.SellerStoreDtos.DelistingDraft;
import com.kovil.seller.api.SellerStoreDtos.DelistingRequestView;
import com.kovil.seller.api.SellerStoreDtos.StoreSettingsDraft;
import com.kovil.seller.api.SellerStoreDtos.StoreSettingsView;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/** Store settings (S-05) and delisting requests (#245, #343) for the caller's seller profile. */
@Service
public class StoreSettingsService implements SellerShippingFees {

  static final long MAX_FEE_KRW = 100_000L;
  static final long MAX_THRESHOLD_KRW = 10_000_000L;
  static final int MAX_INTRO_CHARS = 2000;
  static final int MAX_ADDRESS_CHARS = 300;
  static final int MAX_REASON_CHARS = 500;
  static final int DEFAULT_DISPATCH_DAYS = 2;
  static final int MAX_DISPATCH_DAYS = 7;

  private static final Pattern MOBILE = Pattern.compile("01[0-9]{8,9}");
  private static final Logger LOG = LoggerFactory.getLogger(StoreSettingsService.class);
  private static final StoreSettingsView EMPTY =
      new StoreSettingsView("", "", 0L, null, "", 0L, "", DEFAULT_DISPATCH_DAYS, null);

  private final SellerRepository sellers;
  private final StoreSettingsRepository store;
  private final IntroTranslator translator;

  public StoreSettingsService(
      SellerRepository sellers, StoreSettingsRepository store, IntroTranslator translator) {
    this.sellers = sellers;
    this.store = store;
    this.translator = translator;
  }

  public StoreSettingsView get(long userId) {
    requireSeller(userId);
    return store.find(userId).orElse(EMPTY);
  }

  /**
   * Full replacement. The English introduction is re-translated only when the Korean text changes.
   */
  public StoreSettingsView update(long userId, StoreSettingsDraft draft) {
    requireSeller(userId);
    String introKo = text(draft.introKo(), MAX_INTRO_CHARS, "introKo");
    String introEn =
        store
            .find(userId)
            .filter(current -> current.introKo().equals(introKo))
            .map(StoreSettingsView::introEn)
            .orElseGet(() -> translate(introKo));
    StoreSettingsView saved =
        new StoreSettingsView(
            introKo,
            introEn,
            amount(draft.shippingFeeKrw(), MAX_FEE_KRW, "shippingFeeKrw"),
            threshold(draft.freeShippingMinKrw()),
            text(draft.returnAddress(), MAX_ADDRESS_CHARS, "returnAddress"),
            amount(draft.returnFeeKrw(), MAX_FEE_KRW, "returnFeeKrw"),
            phone(draft.alimtalkPhone()),
            dispatchDays(draft.dispatchDeadlineDays()),
            null);
    store.upsert(userId, saved);
    return saved;
  }

  /** Buyer shipping quote for one seller sub-total. Seller without settings charges nothing. */
  @Override
  public ShippingQuote quote(long sellerId, long subtotalKrw) {
    return store
        .find(sellerId)
        .map(
            s ->
                new ShippingQuote(
                    ShippingFeePolicy.feeFor(
                        subtotalKrw, s.shippingFeeKrw(), s.freeShippingMinKrw()),
                    s.freeShippingMinKrw()))
        .orElse(new ShippingQuote(0L, null));
  }

  @Override
  public ShippingQuote quote(long sellerId, long subtotalKrw, Collection<UUID> productIds) {
    Optional<StoreSettingsView> settings = store.find(sellerId);
    long storeFee = settings.map(StoreSettingsView::shippingFeeKrw).orElse(0L);
    Long threshold = settings.map(StoreSettingsView::freeShippingMinKrw).orElse(null);
    long base = ShippingFeePolicy.groupBaseFee(storeFee, store.productFees(sellerId, productIds));
    return new ShippingQuote(ShippingFeePolicy.feeFor(subtotalKrw, base, threshold), threshold);
  }

  /**
   * Records the seller's delisting request. Only one may be open at a time. Order, claim and
   * settlement gating (S-35) is not applied here yet.
   */
  public DelistingRequestView requestDelisting(long userId, DelistingDraft draft) {
    requireSeller(userId);
    String reason = text(draft == null ? null : draft.reason(), MAX_REASON_CHARS, "reason");
    try {
      return store.insertDelisting(userId, reason);
    } catch (DuplicateKeyException e) {
      throw SellerErrors.conflict(SellerErrors.DELISTING_OPEN, "Delisting already requested");
    }
  }

  private void requireSeller(long userId) {
    if (!sellers.profileExistsForUser(userId)) {
      throw SellerErrors.forbidden();
    }
  }

  private String translate(String korean) {
    if (korean.isEmpty()) {
      return "";
    }
    try {
      return translator.toEnglish(korean).filter(t -> t.length() <= MAX_INTRO_CHARS).orElse("");
    } catch (RuntimeException e) {
      // Save the Korean text anyway; the English copy stays empty and the UI falls back to Korean.
      LOG.warn("store intro translation failed: {}", e.getClass().getSimpleName());
      return "";
    }
  }

  private static String text(String raw, int max, String field) {
    String value = raw == null ? "" : raw.strip();
    if (value.length() > max) {
      throw SellerErrors.invalid(field + " must be at most " + max + " characters");
    }
    return value;
  }

  private static long amount(Long raw, long max, String field) {
    long value = raw == null ? 0L : raw;
    if (value < 0 || value > max) {
      throw SellerErrors.invalid(field + " must be between 0 and " + max);
    }
    return value;
  }

  /** Null means no free-shipping threshold. */
  static Long threshold(Long raw) {
    if (raw == null) {
      return null;
    }
    if (raw <= 0 || raw > MAX_THRESHOLD_KRW) {
      throw SellerErrors.invalid("freeShippingMinKrw must be between 1 and " + MAX_THRESHOLD_KRW);
    }
    return raw;
  }

  /** Ship-by deadline in business days after payment (발송 기한). Null means the default. */
  static int dispatchDays(Integer raw) {
    if (raw == null) {
      return DEFAULT_DISPATCH_DAYS;
    }
    if (raw < 1 || raw > MAX_DISPATCH_DAYS) {
      throw SellerErrors.invalid("dispatchDeadlineDays must be between 1 and " + MAX_DISPATCH_DAYS);
    }
    return raw;
  }

  /** Strips spaces and hyphens. Empty means no AlimTalk number. */
  static String phone(String raw) {
    String digits = raw == null ? "" : raw.replaceAll("[\\s-]", "");
    if (!digits.isEmpty() && !MOBILE.matcher(digits).matches()) {
      throw SellerErrors.invalid("alimtalkPhone must be a Korean mobile number");
    }
    return digits;
  }
}
