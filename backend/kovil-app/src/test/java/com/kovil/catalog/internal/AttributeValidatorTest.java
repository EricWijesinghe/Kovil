package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AttributeValidatorTest {

  private static final List<AttributeSpec> FOOD =
      List.of(
          new AttributeSpec("expiry_date", "DATE", List.of(), true, "b", "Expiry", "소비기한"),
          new AttributeSpec(
              "storage", "ENUM", List.of("ambient", "frozen"), true, "b", "Storage", "보관"),
          new AttributeSpec("origin_country", "COUNTRY", List.of(), true, "b", "Origin", "원산지"),
          new AttributeSpec("allergens", "TEXT_LIST", List.of(), true, "b", "Allergens", "알레르기"),
          new AttributeSpec("halal", "BOOL", List.of(), false, null, "Halal", "할랄"));

  private static Map<String, Object> validFood() {
    return Map.of(
        "expiry_date", "2027-01-31",
        "storage", "ambient",
        "origin_country", "KR",
        "allergens", List.of("milk"));
  }

  @Test
  void acceptsCompleteFoodAttributes() {
    assertThat(AttributeValidator.validate(FOOD, validFood())).containsEntry("storage", "ambient");
  }

  @Test
  void rejectsMissingRequiredField() {
    Map<String, Object> missing = new java.util.HashMap<>(validFood());
    missing.remove("origin_country");

    assertThatThrownBy(() -> AttributeValidator.validate(FOOD, missing))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("origin_country");
  }

  @Test
  void rejectsUnknownKeyAndBadValues() {
    Map<String, Object> unknown = Map.of("colour", "red");
    Map<String, Object> badDate = Map.of("expiry_date", "31/01/2027");
    Map<String, Object> badEnum = Map.of("storage", "chilled");
    Map<String, Object> badCountry = Map.of("origin_country", "Korea");

    assertThatThrownBy(() -> AttributeValidator.validate(FOOD, unknown))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> AttributeValidator.validate(FOOD, badDate))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> AttributeValidator.validate(FOOD, badEnum))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> AttributeValidator.validate(FOOD, badCountry))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void emptyAllergenListMeansNone() {
    Map<String, Object> none = new java.util.HashMap<>(validFood());
    none.put("allergens", List.of());

    assertThat(AttributeValidator.validate(FOOD, none)).containsEntry("allergens", List.of());
  }

  @Test
  void longTextAcceptsFullIngredientListBeyondShortTextCap() {
    List<AttributeSpec> cosmetics =
        List.of(new AttributeSpec("ingredients", "LONG_TEXT", List.of(), true, "b", "I", "전성분"));
    String full = "정제수, 글리세린, ".repeat(60);

    assertThat(full.length()).isGreaterThan(500);
    assertThat(AttributeValidator.validate(cosmetics, Map.of("ingredients", full)))
        .containsEntry("ingredients", full);
    assertThatThrownBy(
            () -> AttributeValidator.validate(cosmetics, Map.of("ingredients", "x".repeat(5001))))
        .isInstanceOf(ApiException.class);
  }
}
