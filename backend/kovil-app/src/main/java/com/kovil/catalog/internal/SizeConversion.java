package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.SizeConversionRow;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * KR size to US/EU/UK/JP reference sizes per category table (service plan 2.11: tops, bottoms,
 * shoes, underwear), plus cm to inch. Reference only: the consumer view labels every converted
 * value "for reference". Served to the seller registration preview and the product size chart.
 */
public final class SizeConversion {

  static final double CM_PER_INCH = 2.54;

  /** Which conversion table a product uses, decided by its category and the category's parents. */
  public enum SizeKind {
    TOPS,
    BOTTOMS,
    SHOES,
    UNDERWEAR;

    private static final Map<SizeKind, Set<String>> SLUGS =
        Map.of(
            SHOES, Set.of("shoes"),
            UNDERWEAR, Set.of("underwear", "lingerie"),
            BOTTOMS, Set.of("bottoms", "pants", "skirts"));

    /** Shoes, then underwear, then bottoms win over the default tops table. */
    static SizeKind fromSlugs(Collection<String> categorySlugs) {
      for (SizeKind kind : List.of(SHOES, UNDERWEAR, BOTTOMS)) {
        if (categorySlugs.stream().anyMatch(SLUGS.get(kind)::contains)) {
          return kind;
        }
      }
      return TOPS;
    }

    /**
     * {@code tops}, {@code bottoms}, {@code shoes} or {@code underwear}; anything else is empty.
     */
    public static Optional<SizeKind> fromPath(String segment) {
      String key = segment == null ? "" : segment.trim().toUpperCase(Locale.ROOT);
      for (SizeKind kind : values()) {
        if (kind.name().equals(key)) {
          return Optional.of(kind);
        }
      }
      return Optional.empty();
    }
  }

  // Women's sizes. 44, 55 and 66 follow the MVP prototype (s-reg-2); 77 and 88 continue the same
  // steps (one US/UK step pair, one EU pair, two JP sizes per KR size).
  static final List<Reference> TOPS =
      List.of(
          new Reference("44", "0–2", "32–34", "4–6", "5–7"),
          new Reference("55", "4–6", "36", "8", "9"),
          new Reference("66", "8–10", "38–40", "10–12", "11–13"),
          new Reference("77", "12–14", "42–44", "14–16", "15–17"),
          new Reference("88", "16–18", "46–48", "18–20", "19–21"));

  // Women's bottoms by waist in inches, the size Korean shops sell denim and slacks in.
  static final List<Reference> BOTTOMS =
      List.of(
          new Reference("24", "0", "32", "4", "5"),
          new Reference("25", "2", "34", "6", "7"),
          new Reference("26", "4", "36", "8", "9"),
          new Reference("27", "6", "38", "10", "11"),
          new Reference("28", "8", "40", "12", "13"),
          new Reference("29", "10", "42", "14", "15"),
          new Reference("30", "12", "44", "16", "17"),
          new Reference("32", "14", "46", "18", "19"),
          new Reference("34", "16", "48", "20", "21"));

  // Women's shoes by foot length in millimetres (KR and JP are both length based).
  static final List<Reference> SHOES =
      List.of(
          new Reference("220", "5", "35", "2.5", "22"),
          new Reference("225", "5.5", "35.5", "3", "22.5"),
          new Reference("230", "6", "36", "3.5", "23"),
          new Reference("235", "6.5", "37", "4", "23.5"),
          new Reference("240", "7", "37.5", "4.5", "24"),
          new Reference("245", "7.5", "38", "5", "24.5"),
          new Reference("250", "8", "39", "5.5", "25"),
          new Reference("255", "8.5", "39.5", "6", "25.5"),
          new Reference("260", "9", "40", "6.5", "26"),
          new Reference("265", "9.5", "40.5", "7", "26.5"),
          new Reference("270", "10", "41", "7.5", "27"));

  // Bras by underbust band (cup letters A-D match; KR/EU/JP E is US/UK DD), then briefs by KR hip
  // size 85-100 (S-XL).
  static final List<Reference> UNDERWEAR =
      List.of(
          new Reference("65", "30", "65", "30", "65"),
          new Reference("70", "32", "70", "32", "70"),
          new Reference("75", "34", "75", "34", "75"),
          new Reference("80", "36", "80", "36", "80"),
          new Reference("85", "38", "85", "38", "85"),
          new Reference("90", "S", "36–38", "8–10", "M"),
          new Reference("95", "M", "40–42", "12–14", "L"),
          new Reference("100", "L", "44–46", "16–18", "LL"));

  private static final Map<SizeKind, List<Reference>> TABLES =
      Map.of(
          SizeKind.TOPS, TOPS,
          SizeKind.BOTTOMS, BOTTOMS,
          SizeKind.SHOES, SHOES,
          SizeKind.UNDERWEAR, UNDERWEAR);

  record Reference(String kr, String us, String eu, String uk, String jp) {}

  private SizeConversion() {}

  /** The tops table for the registration preview and the consumer size chart. */
  public static List<SizeConversionRow> tops() {
    return rows(SizeKind.TOPS);
  }

  /** One category table as API rows. */
  public static List<SizeConversionRow> rows(SizeKind kind) {
    return TABLES.get(kind).stream()
        .map(r -> new SizeConversionRow(r.kr(), r.us(), r.eu(), r.uk(), r.jp()))
        .toList();
  }

  static Optional<Reference> lookup(SizeKind kind, String krSize) {
    String key = krSize == null ? "" : krSize.trim();
    return TABLES.get(kind).stream().filter(r -> r.kr().equals(key)).findFirst();
  }

  /**
   * References for the distinct sizes a product sells, in first-seen order; sizes the product's
   * table does not know are skipped.
   */
  static List<Reference> forSizes(SizeKind kind, Collection<String> sizes) {
    return sizes.stream()
        .distinct()
        .map(size -> lookup(kind, size))
        .flatMap(Optional::stream)
        .toList();
  }

  /** Rounds to one decimal place, the precision shown to shoppers. */
  static double cmToInches(double cm) {
    return Math.round(cm / CM_PER_INCH * 10) / 10.0;
  }
}
