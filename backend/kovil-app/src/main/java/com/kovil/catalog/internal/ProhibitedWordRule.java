package com.kovil.catalog.internal;

import com.kovil.catalog.api.ProductCheckInput;
import com.kovil.catalog.api.ProductValidationRule;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Rejects registrations whose text makes a prohibited claim (case-insensitive substring). */
@Component
class ProhibitedWordRule implements ProductValidationRule {

  /** shortcut: fixed starter list, move to config once the policy team owns the list. */
  static final List<String> PROHIBITED = List.of("guaranteed cure", "miracle cure", "완치", "기적의 효과");

  static final String CODE = "PROHIBITED_WORD";

  @Override
  public Optional<String> violation(ProductCheckInput input) {
    String text =
        String.join(
                " ",
                nullToEmpty(input.title()),
                nullToEmpty(input.description()),
                nullToEmpty(input.brand()))
            .toLowerCase(Locale.ROOT);
    return PROHIBITED.stream().anyMatch(text::contains) ? Optional.of(CODE) : Optional.empty();
  }

  private static String nullToEmpty(String value) {
    return value == null ? "" : value;
  }
}
