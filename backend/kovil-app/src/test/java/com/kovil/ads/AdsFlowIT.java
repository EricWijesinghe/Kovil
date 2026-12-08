package com.kovil.ads;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.kovil.ads.AdEventService.Outcome;
import com.kovil.ads.api.AdsDtos.CampaignView;
import com.kovil.ads.api.AdsDtos.SellerCampaignPatch;
import com.kovil.ads.api.AdsDtos.SellerCampaignRequest;
import com.kovil.ads.api.AdsDtos.ServeResponse;
import com.kovil.shared.error.ProblemException;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Serve, dedup, and budget guard against real V20 tables. */
class AdsFlowIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static ServingService serving;
  private static AdEventService events;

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
    ServeRepository repository = new ServeRepository(jdbc);
    serving = new ServingService(repository);
    events = new AdEventService(repository);
  }

  @Test
  void servesOnceThenDedupsImpressionAndGuardsBudget() {
    UUID campaign = seedCampaign(40L);
    Instant now = Instant.now();

    ServeResponse served =
        serving
            .serve(AdPlacement.HOME_BANNER, "ko", UUID.randomUUID().toString(), now, 1L)
            .orElseThrow();
    assertThat(served.kind()).isEqualTo("BLOCK");

    assertThat(events.record(served.serveId(), "IMPRESSION")).isEqualTo(Outcome.RECORDED);
    assertThat(events.record(served.serveId(), "IMPRESSION")).isEqualTo(Outcome.DUPLICATE);
    assertThat(spent(campaign)).isEqualTo(30L);

    assertThat(events.record(served.serveId(), "CLICK")).isEqualTo(Outcome.IGNORED);

    ServeResponse second =
        serving
            .serve(AdPlacement.HOME_BANNER, "ko", UUID.randomUUID().toString(), now, 1L)
            .orElseThrow();
    assertThatThrownBy(() -> events.record(second.serveId(), "IMPRESSION"))
        .isInstanceOf(ProblemException.class);
  }

  /** Seller A cannot read or edit seller B's campaign; each seller sees only their own list. */
  @Test
  void sellerCampaignsAreScopedToTheirOwner() {
    AdsRepository repository = new AdsRepository(jdbc);
    AdminAdService admin =
        new AdminAdService(
            repository, mock(HtmlCreativeValidator.class), mock(BlockCreativeValidator.class));
    SellerAdService sellers =
        new SellerAdService(
            repository, admin, new AdminAdQueryService(repository, new AdsAdminQueries(jdbc)));
    Instant now = Instant.now();
    UUID campaign =
        sellers.create(
            7L,
            new SellerCampaignRequest(
                "Mine", 500L, 10_000L, now.minusSeconds(3600), now.plusSeconds(3600)));

    assertThat(sellers.list(7L)).extracting(CampaignView::id).containsExactly(campaign);
    assertThat(sellers.list(8L)).isEmpty();
    assertThatThrownBy(
            () -> sellers.update(8L, campaign, new SellerCampaignPatch(null, 900L, null, "PAUSED")))
        .isInstanceOf(ProblemException.class);
    assertThatThrownBy(() -> sellers.stats(8L, campaign)).isInstanceOf(ProblemException.class);
    assertThat(
            sellers
                .update(7L, campaign, new SellerCampaignPatch(null, 900L, null, "PAUSED"))
                .status())
        .isEqualTo("PAUSED");
  }

  private static UUID seedCampaign(long budget) {
    UUID campaign = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO ad_campaign (id, name, owner_type, owner_id, pricing_model, bid_krw, budget_krw,
                                     status, start_at, end_at, pacing)
            VALUES (:id, 'it', 'STAFF', 'it', 'FIXED', 30, :budget, 'ACTIVE',
                    now() - interval '1 day', now() + interval '1 day', 'ASAP')
            """)
        .param("id", campaign)
        .param("budget", budget)
        .update();
    jdbc.sql("INSERT INTO ad_flight (id, campaign_id, placement) VALUES (:id, :c, 'HOME_BANNER')")
        .param("id", UUID.randomUUID())
        .param("c", campaign)
        .update();
    jdbc.sql(
            """
            INSERT INTO ad_creative (id, campaign_id, kind, variant, payload, review_status)
            VALUES (:id, :c, 'BLOCK', 'A', CAST('{"headline":"h"}' AS jsonb), 'APPROVED')
            """)
        .param("id", UUID.randomUUID())
        .param("c", campaign)
        .update();
    return campaign;
  }

  private static long spent(UUID campaign) {
    return jdbc.sql("SELECT spent_krw FROM ad_campaign WHERE id = :id")
        .param("id", campaign)
        .query(Long.class)
        .single();
  }
}
