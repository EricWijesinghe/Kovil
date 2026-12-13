package com.kovil.survey.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.survey.api.SurveyDtos.StyleSurveyRequest;
import com.kovil.survey.api.SurveyDtos.StyleSurveyView;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;

/** Survey answer validation. Pure: no I/O, so every rule is unit-testable. */
final class StyleSurveyRules {

  static final int MIN_STYLES = 2;
  static final int MAX_STYLES = 6;
  static final int MAX_CATEGORIES = 10;
  static final int MAX_SIZE_LENGTH = 12;
  static final long MAX_BUDGET_KRW = 10_000_000L;
  static final int MIN_HEIGHT_CM = 100;
  static final int MAX_HEIGHT_CM = 250;

  static final Set<String> STYLES =
      Set.of("minimal", "street", "lovely", "casual", "office", "vintage");
  static final Set<String> CATEGORIES =
      Set.of(
          "outer",
          "knit",
          "dress",
          "pants",
          "skirts",
          "shoes",
          "bags",
          "skincare",
          "makeup",
          "hair");
  static final Set<String> SIZE_SYSTEMS = Set.of("US", "EU", "UK", "JP");

  private StyleSurveyRules() {}

  static StyleSurveyView validate(StyleSurveyRequest r) {
    List<String> styles = distinctCodes(r.styles(), STYLES, MIN_STYLES, MAX_STYLES, "styles");
    List<String> categories =
        distinctCodes(r.categories(), CATEGORIES, 0, MAX_CATEGORIES, "categories");
    String sizeSystem = sizeSystem(r.sizeSystem(), r.size());
    String size = size(r.size(), sizeSystem);
    budget(r.budgetMinKrw(), r.budgetMaxKrw());
    String waist = waist(r.waist(), sizeSystem);
    height(r.heightCm());
    return new StyleSurveyView(
        styles,
        categories,
        sizeSystem,
        size,
        r.budgetMinKrw(),
        r.budgetMaxKrw(),
        waist,
        r.heightCm());
  }

  private static String waist(String waist, String system) {
    if (waist == null) {
      return null;
    }
    String trimmed = waist.trim();
    if (system == null || trimmed.isEmpty() || trimmed.length() > MAX_SIZE_LENGTH) {
      throw invalid("waist must be 1 to " + MAX_SIZE_LENGTH + " characters with a sizeSystem");
    }
    return trimmed;
  }

  private static void height(Integer cm) {
    if (cm != null && (cm < MIN_HEIGHT_CM || cm > MAX_HEIGHT_CM)) {
      throw invalid("heightCm must be " + MIN_HEIGHT_CM + " to " + MAX_HEIGHT_CM);
    }
  }

  private static List<String> distinctCodes(
      List<String> raw, Set<String> allowed, int min, int max, String field) {
    List<String> list = raw == null ? List.of() : raw.stream().distinct().toList();
    if (list.size() < min || list.size() > max) {
      throw invalid(field + " must hold " + min + " to " + max + " choices");
    }
    // Set.of().contains(null) throws, so null entries are rejected before the lookup.
    if (list.stream().anyMatch(c -> c == null || !allowed.contains(c))) {
      throw invalid(field + " has an unknown choice");
    }
    return list;
  }

  private static String sizeSystem(String system, String size) {
    if (system == null) {
      if (size != null) {
        throw invalid("sizeSystem is required with size");
      }
      return null;
    }
    if (!SIZE_SYSTEMS.contains(system)) {
      throw invalid("sizeSystem is not supported");
    }
    return system;
  }

  private static String size(String size, String system) {
    if (size == null) {
      return null;
    }
    String trimmed = size.trim();
    if (system == null || trimmed.isEmpty() || trimmed.length() > MAX_SIZE_LENGTH) {
      throw invalid("size must be 1 to " + MAX_SIZE_LENGTH + " characters with a sizeSystem");
    }
    return trimmed;
  }

  private static void budget(Long min, Long max) {
    if ((min == null) != (max == null)) {
      throw invalid("budgetMinKrw and budgetMaxKrw go together");
    }
    if (min == null) {
      return;
    }
    if (min < 0 || max > MAX_BUDGET_KRW || min > max) {
      throw invalid("budget must satisfy 0 <= min <= max <= " + MAX_BUDGET_KRW);
    }
  }

  private static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, detail);
  }
}
