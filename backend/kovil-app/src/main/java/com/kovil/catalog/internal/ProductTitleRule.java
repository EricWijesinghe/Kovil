package com.kovil.catalog.internal;

import com.kovil.catalog.api.ProductCheckInput;
import com.kovil.catalog.api.ProductValidationRule;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Title rule shown on the registration screen: 5-100 characters, starts with the brand, no hashtags
 * or emoji. Applied at bulk upload (row error) and on submit (failing products go to manual
 * review).
 */
@Component
final class ProductTitleRule implements ProductValidationRule {

  static final int MIN_LENGTH = 5;
  static final int MAX_LENGTH = 100;
  private static final Pattern EMOJI_OR_HASHTAG = Pattern.compile("[#\\p{So}]");

  @Override
  public Optional<String> violation(ProductCheckInput input) {
    return check(input.title(), input.brand());
  }

  static Optional<String> check(String title, String brand) {
    String t = title == null ? "" : title.trim();
    String b = brand == null ? "" : brand.trim();
    if (t.length() < MIN_LENGTH || t.length() > MAX_LENGTH) {
      return Optional.of("TITLE_LENGTH");
    }
    if (EMOJI_OR_HASHTAG.matcher(t).find()) {
      return Optional.of("TITLE_SYMBOLS");
    }
    if (b.isEmpty() || !t.toLowerCase().startsWith(b.toLowerCase())) {
      return Optional.of("TITLE_BRAND_PREFIX");
    }
    return Optional.empty();
  }
}
