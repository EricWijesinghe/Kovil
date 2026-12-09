package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.catalog.api.CatalogDtos.TranslationPreview;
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
  void dormantProviderLeavesImageOriginal() {
    UUID pid = UUID.randomUUID();
    long product = insertProduct(pid, "울 코트", "따뜻한 코트");
    insertImage(product, "https://cdn.example/o2.jpg");

    service(TranslationStub.fake()).translateImages(product, "en");

    assertThat(repo().detailImages(product, "en").get(0).translatedUrl()).isNull();
  }

  @Test
  void sellerEditedEnglishNameWinsOverProviderAndSurvivesApproval() {
    UUID pid = UUID.randomUUID();
    long product = insertProduct(pid, "울 코트", "따뜻한 코트");
    ProductTranslationService service = service(TranslationStub.fake());

    service.translateOnSave(product, "울 코트", "따뜻한 코트", "Wool Coat");
    service.translateProduct(
        new ProductTranslationService.Source(product, "울 코트", "따뜻한 코트", "ko", true));

    CatalogQueryRepository.DetailCore core = repo().detailCore(pid, "en").orElseThrow();
    assertThat(core.title()).isEqualTo("Wool Coat");
  }

  @Test
  void blankEnglishNameRevertsToProviderText() {
    UUID pid = UUID.randomUUID();
    long product = insertProduct(pid, "울 코트", "따뜻한 코트");
    ProductTranslationService service = service(TranslationStub.fake());
    service.translateOnSave(product, "울 코트", "따뜻한 코트", "Wool Coat");

    service.translateOnSave(product, "울 코트", "따뜻한 코트", "");

    assertThat(repo().detailCore(pid, "en").orElseThrow().title()).isEqualTo("[en] 울 코트");
  }

  @Test
  void previewReportsDormantProviderAsNotTranslated() {
    TranslationPreview preview = service(TranslationStub.fake()).preview("울 코트", "따뜻한 코트");

    assertThat(preview.translated()).isTrue();
    assertThat(preview.titleEn()).isEqualTo("[en] 울 코트");
    assertThat(
            service(TranslationStub.withOutcome(Outcome.FALLBACK_ORIGINAL))
                .preview("울 코트", "따뜻한 코트")
                .translated())
        .isFalse();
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
