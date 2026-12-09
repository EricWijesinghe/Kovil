package com.kovil.catalog.internal;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * KR top size to US/EU/UK/JP reference sizes, plus cm to inch. Reference only: the consumer view
 * labels every converted value "for reference".
 */
final class SizeConversion {

  static final double CM_PER_INCH = 2.54;

  // shortcut: tops table only; bottoms, shoes and underwear tables wait on spec 2.11 confirmation.
  static final List<Reference> TOPS =
      List.of(
          new Reference("55", "4", "34", "6", "7"),
          new Reference("66", "8", "36", "10", "9"),
          new Reference("77", "12", "38", "14", "11"),
          new Reference("88", "14", "40", "16", "13"));

  record Reference(String kr, String us, String eu, String uk, String jp) {}

  private SizeConversion() {}

  static Optional<Reference> lookupTop(String krSize) {
    String key = krSize == null ? "" : krSize.trim();
    return TOPS.stream().filter(r -> r.kr().equals(key)).findFirst();
  }

  /**
   * Review-queue line for a product's size labels: "66: US 8 / EU 36 / UK 10 / JP 9". Sizes outside
   * the tops table are listed as-is so staff still see every size on the product.
   */
  static String describe(List<String> sizes) {
    if (sizes == null || sizes.isEmpty()) {
      return "";
    }
    return sizes.stream()
        .map(
            size ->
                lookupTop(size)
                    .map(
                        r ->
                            size + ": US " + r.us() + " / EU " + r.eu() + " / UK " + r.uk()
                                + " / JP " + r.jp())
                    .orElse(size))
        .collect(Collectors.joining(", "));
  }

  /** Rounds to one decimal place, the precision shown to shoppers. */
  static double cmToInches(double cm) {
    return Math.round(cm / CM_PER_INCH * 10) / 10.0;
  }
}
