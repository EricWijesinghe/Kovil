package com.kovil.payment.internal;

import com.kovil.payment.api.PaymentMethodDtos.MethodList;
import com.kovil.payment.api.PaymentMethodDtos.MethodOption;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Checkout method list and per-buyer last-used memory. Money is not touched here. */
@Service
public class PaymentMethodService {

  private static final String OVERSEAS_CARD = "OVERSEAS_CARD";

  private final PaymentMethodRepository methods;

  PaymentMethodService(PaymentMethodRepository methods) {
    this.methods = methods;
  }

  public MethodList listFor(long buyerId) {
    List<MethodOption> options =
        methods.enabledOptions().stream()
            .map(o -> new MethodOption(o.method(), o.pgFeeBp()))
            .toList();
    Optional<String> last = methods.lastUsed(buyerId);
    String lastUsed = last.orElse(null);
    return new MethodList(options, lastUsed, preselect(options, lastUsed));
  }

  /** Stores the method the buyer chose. Disabled or unknown methods are rejected. */
  public void rememberLastUsed(long buyerId, String method) {
    if (!methods.isEnabled(method)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "payment method is not available");
    }
    methods.saveLastUsed(buyerId, method);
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
