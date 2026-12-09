package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.SizeConversionRow;
import java.util.List;

/**
 * KR top size to US/EU/UK/JP reference sizes, plus cm to inch. Reference only: the consumer view
 * labels every converted value "for reference". Served to the seller registration preview.
 */
public final class SizeConversion {

  static final double CM_PER_INCH = 2.54;

  // Ranges for 44 and 55 / 66 follow the MVP prototype (s-reg-2). 77 and 88 have no prototype row.
  // shortcut: tops table only; bottoms, shoes and underwear tables wait on spec 2.11 confirmation.
  static final List<SizeConversionRow> TOPS =
      List.of(
          new SizeConversionRow("44", "0–2", "32–34", "4–6", "5–7"),
          new SizeConversionRow("55", "4–6", "36", "8", "9"),
          new SizeConversionRow("66", "8–10", "38–40", "10–12", "11–13"),
          new SizeConversionRow("77", "12", "38", "14", "11"),
          new SizeConversionRow("88", "14", "40", "16", "13"));

  private SizeConversion() {}

  /** The tops table for the registration preview and the consumer size chart. */
  public static List<SizeConversionRow> tops() {
    return TOPS;
  }

  /** Rounds to one decimal place, the precision shown to shoppers. */
  static double cmToInches(double cm) {
    return Math.round(cm / CM_PER_INCH * 10) / 10.0;
  }
}
