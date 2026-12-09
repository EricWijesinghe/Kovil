package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.ColorOption;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Standard colour list. A seller's free colour name maps to one code; the free name is kept as
 * typed.
 */
enum ColorStandard {
  BLACK("black", "Black", "블랙"),
  WHITE("white", "White", "화이트"),
  GREY("grey", "Grey", "그레이"),
  NAVY("navy", "Navy", "네이비"),
  BEIGE("beige", "Beige", "베이지"),
  BROWN("brown", "Brown", "브라운"),
  RED("red", "Red", "레드"),
  PINK("pink", "Pink", "핑크"),
  BLUE("blue", "Blue", "블루"),
  GREEN("green", "Green", "그린"),
  YELLOW("yellow", "Yellow", "옐로우"),
  IVORY("ivory", "Ivory", "아이보리");

  private final String code;
  private final String nameEn;
  private final String nameKo;

  ColorStandard(String code, String nameEn, String nameKo) {
    this.code = code;
    this.nameEn = nameEn;
    this.nameKo = nameKo;
  }

  String code() {
    return code;
  }

  String nameEn() {
    return nameEn;
  }

  String nameKo() {
    return nameKo;
  }

  /**
   * Standard colour a variant resolves to: an explicit link wins, otherwise the free name must
   * match.
   */
  static Optional<ColorStandard> resolve(String freeName, String linkedCode) {
    if (linkedCode == null || linkedCode.isBlank()) {
      return matchFreeName(freeName);
    }
    return Arrays.stream(values()).filter(c -> c.code.equals(linkedCode)).findFirst();
  }

  /** Standard colours in picker order, for the seller colour-link step. */
  static List<ColorOption> options() {
    return Arrays.stream(values()).map(c -> new ColorOption(c.code, c.nameEn, c.nameKo)).toList();
  }

  /**
   * Matches a free colour name against the code, English name or Korean name (case and edge spaces
   * ignored).
   */
  static Optional<ColorStandard> matchFreeName(String freeName) {
    if (freeName == null) return Optional.empty();
    String key = freeName.trim().toLowerCase(Locale.ROOT);
    if (key.isEmpty()) return Optional.empty();
    return Arrays.stream(values())
        .filter(
            c ->
                key.equals(c.code)
                    || key.equals(c.nameEn.toLowerCase(Locale.ROOT))
                    || key.equals(c.nameKo))
        .findFirst();
  }
}
