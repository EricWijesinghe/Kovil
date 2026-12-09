package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs V70 seeds: needs hub, food/daily-goods trees and inherited attribute schemas. */
class NewcomerRepositoryTest extends PostgresIntegrationTest {

  private static NewcomerRepository repository;

  @BeforeAll
  static void migrateAndWire() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    JdbcClient jdbc =
        JdbcClient.create(
            new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
    repository = new NewcomerRepository(jdbc);
  }

  @Test
  void needsAreOrderedAndLocalised() {
    List<NewcomerRepository.NeedRow> needs = repository.needs();

    assertThat(needs)
        .extracting(NewcomerRepository.NeedRow::slug)
        .containsExactly("first-week", "kitchen", "bathroom", "sim-bank");
    assertThat(needs.get(1).nameKo()).isEqualTo("주방");
  }

  @Test
  void unknownNeedIsEmpty() {
    assertThat(repository.need("no-such-need")).isEmpty();
  }

  @Test
  void simBankHasNoCategoriesUntilLegalReview() {
    assertThat(repository.categoriesFor("sim-bank")).isEmpty();
  }

  @Test
  void kitchenNeedLinksKitchenwareAndPantry() {
    assertThat(repository.categoriesFor("kitchen"))
        .extracting(NewcomerRepository.CategoryRow::slug)
        .containsExactlyInAnyOrder("home-kitchenware", "food-pantry");
  }

  @Test
  void childCategoryInheritsRootFoodSchema() {
    long pantry = repository.categoryIdBySlug("food-pantry").orElseThrow();

    List<AttributeSpec> specs = repository.schemaFor(pantry);

    assertThat(specs)
        .extracting(AttributeSpec::key)
        .contains("expiry_date", "storage", "origin_country", "allergens", "halal");
    AttributeSpec storage = byKey(specs, "storage");
    assertThat(storage.valueType()).isEqualTo("ENUM");
    assertThat(storage.enumValues()).containsExactly("ambient", "refrigerated", "frozen");
    assertThat(storage.required()).isTrue();
    assertThat(storage.labelKo()).isEqualTo("보관 방법");
  }

  @Test
  void optionalFieldKeepsNullLegalBasis() {
    long pantry = repository.categoryIdBySlug("food-pantry").orElseThrow();

    AttributeSpec halal = byKey(repository.schemaFor(pantry), "halal");

    assertThat(halal.required()).isFalse();
    assertThat(halal.legalBasis()).isNull();
    assertThat(halal.enumValues()).isEmpty();
  }

  @Test
  void dailyGoodsSchemaDoesNotLeakFoodFields() {
    long laundry = repository.categoryIdBySlug("daily-laundry").orElseThrow();

    assertThat(repository.schemaFor(laundry))
        .extracting(AttributeSpec::key)
        .containsExactlyInAnyOrder(
            "manufacturer",
            "origin_country",
            "net_weight",
            "material",
            "style",
            "season",
            "gender",
            "age_group",
            "body_type",
            "materials",
            "tags");
  }

  @Test
  void cosmeticsSchemaRequiresMandatoryLabels() {
    long beauty = repository.categoryIdBySlug("beauty").orElseThrow();

    assertThat(repository.schemaFor(beauty))
        .filteredOn(AttributeSpec::required)
        .extracting(AttributeSpec::key)
        .containsExactlyInAnyOrder(
            "ingredients", "expiry_period", "manufacturer", "distributor", "volume");
  }

  @Test
  void unknownProductIsNotOwned() {
    assertThat(repository.ownedProduct(UUID.randomUUID(), 1L)).isEmpty();
  }

  private static AttributeSpec byKey(List<AttributeSpec> specs, String key) {
    return specs.stream().filter(s -> s.key().equals(key)).findFirst().orElseThrow();
  }
}
