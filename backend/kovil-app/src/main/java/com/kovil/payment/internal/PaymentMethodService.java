package com.kovil.payment.internal;

import com.kovil.payment.api.PaymentMethodDtos.MethodList;
import com.kovil.payment.api.PaymentMethodDtos.MethodOption;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.system.api.FeatureFlags;
import com.kovil.system.api.FlagSubject;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Checkout method list and per-buyer last-used memory. Money is not touched here. */
@Service
public class PaymentMethodService {

  /**
   * Phase 2 gate (plan 1.3): easy pays and PayPal stay out of the MVP picker until this flag is on.
   * MVP methods are overseas card, Korean card and bank transfer (a real-time account transfer;
   * virtual accounts are phase 2 and never issued from checkout).
   */
  static final String PHASE2_METHODS_FLAG = "payment.phase2_methods";

  private static final String OVERSEAS_CARD = "OVERSEAS_CARD";

  private static final Set<String> MVP_METHODS =
      Set.of(OVERSEAS_CARD, "KOREAN_CARD", "BANK_TRANSFER");

  private final PaymentMethodRepository methods;
  private final FeatureFlags flags;

  PaymentMethodService(PaymentMethodRepository methods, FeatureFlags flags) {
    this.methods = methods;
    this.flags = flags;
  }

  public MethodList listFor(long buyerId) {
    boolean phase2 = offersPhase2(buyerId);
    List<MethodOption> options =
        methods.enabledOptions().stream()
            .filter(o -> phase2 || MVP_METHODS.contains(o.method()))
            .map(o -> new MethodOption(o.method(), o.pgFeeBp()))
            .toList();
    Optional<String> last = methods.lastUsed(buyerId);
    String lastUsed = last.orElse(null);
    return new MethodList(options, lastUsed, preselect(options, lastUsed));
  }

  /** Stores the method the buyer chose. Disabled or unknown methods are rejected. */
  public void rememberLastUsed(long buyerId, String method) {
    boolean hidden = !MVP_METHODS.contains(method) && !offersPhase2(buyerId);
    if (hidden || !methods.isEnabled(method)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "payment method is not available");
    }
    methods.saveLastUsed(buyerId, method);
  }

  private boolean offersPhase2(long buyerId) {
    return flags.isEnabled(
        PHASE2_METHODS_FLAG, new FlagSubject(String.valueOf(buyerId), Set.of(), null));
  }

  /**
   * Last-used method when it is still enabled, else the overseas card (C-41 default), else the
   * first enabled method, else null.
   */
  static String preselect(List<MethodOption> options, String lastUsed) {
    if (lastUsed != null && options.stream().anyMatch(o -> o.method().equals(lastUsed))) {
      return lastUsed;
    }
    return options.stream()
        .map(MethodOption::method)
        .filter(OVERSEAS_CARD::equals)
        .findFirst()
        .orElse(options.isEmpty() ? null : options.get(0).method());
  }
}
