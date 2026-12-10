package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.catalog.api.CatalogDtos;
import com.kovil.catalog.api.CatalogDtos.ImageTranslation;
import com.kovil.catalog.api.CatalogDtos.TranslationView;
import com.kovil.shared.web.ApiException;
import com.kovil.testing.PostgresIntegrationTest;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationResult;
import com.kovil.translation.api.TranslationResult.Outcome;
import java.util.Optional;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Needs Docker (CI). Write path: text into products.translations, images into
 * product_image_translation.
 */
class ProductTranslationIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;

  @BeforeAll
  static void migrate() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    DataSource ds =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = JdbcClient.create(ds);
  }

  @Test
  void storedTranslationIsReadWithOriginalKept() {
    UUID pid = UUID.randomUUID();
    long product = insertProduct(pid, "울 코트", "따뜻한 코트");
    ProductTranslationService service = service(TranslationStub.fake());

    assertThat(service.translateField(product, "en", "title", "울 코트")).isTrue();

    CatalogQueryRepository.DetailCore core = repo().detailCore(pid, "en").orElseThrow();
    assertThat(core.title()).isEqualTo("[en] 울 코트");
    assertThat(core.originalTitle()).isEqualTo("울 코트");
    assertThat(core.textTranslated()).isTrue();
  }

  @Test
  void failedTranslationClearsStaleTextAndShowsOriginal() {
    UUID pid = UUID.randomUUID();
    long product = insertProduct(pid, "울 코트", "따뜻한 코트");
    service(TranslationStub.fake()).translateField(product, "en", "title", "울 코트");

    boolean stored =
        service(TranslationStub.withOutcome(Outcome.FALLBACK_ORIGINAL))
            .translateField(product, "en", "title", "울 코트 v2");

    assertThat(stored).isFalse();
    CatalogQueryRepository.DetailCore core = repo().detailCore(pid, "en").orElseThrow();
    assertThat(core.title()).isEqualTo("울 코트");
    assertThat(core.textTranslated()).isFalse();
  }

  @Test
  void translatedImageIsServedAndOriginalUrlKept() {
    UUID pid = UUID.randomUUID();
    long product = insertProduct(pid, "울 코트", "따뜻한 코트");
    insertImage(product, "https://cdn.example/o1.jpg");
    ProductTranslationService service =
        service(TranslationStub.imageTo("https://cdn.example/o1-en.jpg"));

    service.translateImages(product, "en");

    var images = repo().detailImages(product, "en");
    assertThat(images).hasSize(1);
    assertThat(images.get(0).translatedUrl()).isEqualTo("https://cdn.example/o1-en.jpg");
    assertThat(images.get(0).url()).isEqualTo("https://cdn.example/o1.jpg");
  }

  @Test
  void translatesIntoEveryTargetLocale() {
    UUID pid = UUID.randomUUID();
    long product = insertProduct(pid, "울 코트", "따뜻한 코트");

    service(TranslationStub.fake())
        .translateProduct(
            new ProductTranslationService.Source(product, "울 코트", "따뜻한 코트", "ko", null));

    for (String lang : ProductTranslationService.TARGET_LOCALES) {
      assertThat(repo().detailCore(pid, lang).orElseThrow().title())
          .as(lang)
          .isEqualTo("[" + lang + "] 울 코트");
    }
  }

  @Test
  void dormantProviderLeavesImageOriginal() {
    UUID pid = UUID.randomUUID();
    long product = insertProduct(pid, "울 코트", "따뜻한 코트");
    insertImage(product, "https://cdn.example/o2.jpg");

    service(TranslationStub.fake()).translateImages(product, "en");

    assertThat(repo().detailImages(product, "en").get(0).translatedUrl()).isNull();
  }

  @Test
  void sellerEditWinsOverMachineTextUntilReverted() {
    UUID pid = UUID.randomUUID();
    long product = insertProduct(pid, "울 코트", "따뜻한 코트");
    ProductTranslationService service = service(TranslationStub.fake());
    service.translateField(product, "en", "title", "울 코트");
    service.saveEdit(product, "en", "title", "Wool coat, edited");

    service.translateField(product, "en", "title", "울 코트 v2");

    assertThat(repo().detailCore(pid, "en").orElseThrow().title()).isEqualTo("Wool coat, edited");
    TranslationView view = service.view(product, "en");
    assertThat(view.titleAuto()).isEqualTo("[en] 울 코트 v2");
    assertThat(view.titleEdited()).isEqualTo("Wool coat, edited");
    assertThat(view.titleSource()).isEqualTo("울 코트");

    service.saveEdit(product, "en", "title", null);

    assertThat(repo().detailCore(pid, "en").orElseThrow().title()).isEqualTo("[en] 울 코트 v2");
    assertThat(service.view(product, "en").titleEdited()).isNull();
  }

  @Test
  void unchangedImageReusesSavedResultAndSkipIsKept() {
    UUID pid = UUID.randomUUID();
    long product = insertProduct(pid, "울 코트", "따뜻한 코트");
    insertImage(product, "https://cdn.example/o3.jpg");
    CountingImages api = new CountingImages("https://cdn.example/o3-en.jpg");
    ProductTranslationService service = service(api);

    service.translateImages(product, "en");
    service.translateImages(product, "en");
    assertThat(api.imageCalls).isEqualTo(1);

    long image = imageId(product);
    assertThat(service.skipImage(product, image, "en").status()).isEqualTo("SKIPPED");
    service.translateImages(product, "en");
    assertThat(api.imageCalls).isEqualTo(1);
    assertThat(repo().detailImages(product, "en").get(0).translatedUrl()).isNull();
  }

  @Test
  void retranslateBypassesSavedResultAndOtherProductsImagesAreNotOwned() {
    UUID pid = UUID.randomUUID();
    long product = insertProduct(pid, "울 코트", "따뜻한 코트");
    insertImage(product, "https://cdn.example/o4.jpg");
    CountingImages api = new CountingImages("https://cdn.example/o4-en.jpg");
    ProductTranslationService service = service(api);
    service.translateImages(product, "en");
    long image = imageId(product);

    ImageTranslation again = service.retranslateImage(product, image, "en");

    assertThat(api.imageCalls).isEqualTo(2);
    assertThat(again.status()).isEqualTo("TRANSLATED");
    long other = insertProduct(UUID.randomUUID(), "다른 상품", "설명");
    assertThatThrownBy(() -> service.retranslateImage(other, image, "en"))
        .isInstanceOf(ApiException.class);
  }

  private static long imageId(long product) {
    return jdbc.sql("SELECT id FROM product_images WHERE product_id = :p")
        .param("p", product)
        .query(Long.class)
        .single();
  }

  /** Counts provider image calls; the text port is a pass-through. */
  private static final class CountingImages implements TranslationApi {
    private final String translated;
    private int imageCalls;

    CountingImages(String translated) {
      this.translated = translated;
    }

    @Override
    public TranslationResult translate(String text, String targetLocale) {
      return new TranslationResult(text, Outcome.UNCHANGED);
    }

    @Override
    public Optional<String> translateImage(String imageUrl, String targetLocale) {
      imageCalls++;
      return Optional.of(translated);
    }
  }

  @Test
  void cosmeticsIngredientsTranslatedWithOriginalAndLabelFields() {
    UUID pid = UUID.randomUUID();
    long product = insertProduct(pid, "립밤", "보습");
    long beauty =
        jdbc.sql("SELECT id FROM categories WHERE slug = 'beauty'").query(Long.class).single();
    jdbc.sql("UPDATE products SET category_id = :c, attrs = CAST(:a AS jsonb) WHERE id = :id")
        .param("c", beauty)
        .param(
            "a",
            "{\"ingredients\":\"정제수, 글리세린\",\"expiry_period\":\"12M\",\"manufacturer\":\"코빌\"}")
        .param("id", product)
        .update();
    assertThat(
            service(TranslationStub.fake())
                .translateField(product, "en", "ingredients", "정제수, 글리세린"))
        .isTrue();

    CatalogDtos.Cosmetics cosmetics = repo().detailCore(pid, "en").orElseThrow().cosmetics();

    assertThat(cosmetics.ingredients()).isEqualTo("[en] 정제수, 글리세린");
    assertThat(cosmetics.originalIngredients()).isEqualTo("정제수, 글리세린");
    assertThat(cosmetics.expiryPeriod()).isEqualTo("12M");
    assertThat(cosmetics.manufacturer()).isEqualTo("코빌");
  }

  @Test
  void nonCosmeticsProductHasNoCosmeticsBlock() {
    UUID pid = UUID.randomUUID();
    insertProduct(pid, "울 코트", "따뜻한 코트");

    assertThat(repo().detailCore(pid, "en").orElseThrow().cosmetics()).isNull();
  }

  private static ProductTranslationService service(TranslationApi api) {
    return new ProductTranslationService(api, jdbc);
  }

  private static CatalogQueryRepository repo() {
    return new CatalogQueryRepository(jdbc);
  }

  private static long insertProduct(UUID pid, String title, String description) {
    long seller = insertUser();
    long category =
        jdbc.sql("SELECT id FROM categories WHERE slug = 'tops'").query(Long.class).single();
    return jdbc.sql(
            """
            INSERT INTO products (public_id, seller_id, category_id, status, title, description, price_krw)
            VALUES (:pid, :seller, :cat, 'LIVE', :title, :description, 39000) RETURNING id
            """)
        .param("pid", pid)
        .param("seller", seller)
        .param("cat", category)
        .param("title", title)
        .param("description", description)
        .query(Long.class)
        .single();
  }

  private static void insertImage(long product, String url) {
    jdbc.sql("INSERT INTO product_images (product_id, url, sort) VALUES (:p, :u, 0)")
        .param("p", product)
        .param("u", url)
        .update();
  }

  private static long insertUser() {
    String phone =
        "+8210"
            + String.format(
                "%08d", Math.abs(UUID.randomUUID().getMostSignificantBits() % 100_000_000L));
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", phone)
        .query(Long.class)
        .single();
  }

  /**
   * Scripted translation port: the fake tags text, the failure stub falls back, the image stub
   * returns a URL.
   */
  private record TranslationStub(Optional<Outcome> outcome, Optional<String> imageUrl)
      implements TranslationApi {

    static TranslationApi fake() {
      return new TranslationStub(Optional.empty(), Optional.empty());
    }

    static TranslationApi withOutcome(Outcome outcome) {
      return new TranslationStub(Optional.of(outcome), Optional.empty());
    }

    static TranslationApi imageTo(String url) {
      return new TranslationStub(Optional.empty(), Optional.of(url));
    }

    @Override
    public TranslationResult translate(String text, String targetLocale) {
      return outcome
          .map(o -> new TranslationResult(text, o))
          .orElseGet(
              () -> new TranslationResult("[" + targetLocale + "] " + text, Outcome.TRANSLATED));
    }

    @Override
    public Optional<String> translateImage(String imageUrl, String targetLocale) {
      return this.imageUrl;
    }
  }
}
