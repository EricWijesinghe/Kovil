package com.kovil.ads.launch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.system.SettingsService;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Needs Docker (CI). Serves one launch creative, enforces the daily cap, and rejects unknown ads.
 */
class LaunchAdFlowIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static LaunchAdRepository repository;
  private static LaunchAdService service;
  private static SettingsService settings;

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
    repository = new LaunchAdRepository(jdbc);
    settings = mock(SettingsService.class);
    service = new LaunchAdService(repository, settings);
    when(settings.resolveBool("ads.launch.enabled")).thenReturn(true);
    when(settings.resolveLong("ads.launch.quiet_period_hours")).thenReturn(0L);
    when(settings.resolveLong("ads.launch.max_per_day")).thenReturn(1L);
    when(settings.resolveLong("ads.launch.skip_after_seconds")).thenReturn(3L);
  }

  @Test
  void servesOneCreativeThenCapsTheDeviceForTheDay() {
    UUID ad = seedActiveAd("ko", "IOS");
    String device = UUID.randomUUID().toString();
    LaunchQuery query =
        new LaunchQuery("ko-KR", "IOS", "1.4.0", device, Instant.now().minusSeconds(86_400L * 30));

    var first = service.serve(query, Instant.now());
    assertThat(first).isPresent();
    assertThat(first.get().ad().id()).isEqualTo(ad);
    assertThat(first.get().countdownSeconds()).isEqualTo(3);

    assertThat(service.recordEvent(ad, device, "IMPRESSION")).isTrue();
    assertThat(service.serve(query, Instant.now())).isEmpty();
  }

  @Test
  void rejectsEventForUnknownAd() {
    assertThat(service.recordEvent(UUID.randomUUID(), UUID.randomUUID().toString(), "CLICK"))
        .isFalse();
  }

  private UUID seedActiveAd(String locale, String platform) {
    UUID id = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO app_launch_ad (id, name, media_kind, media_url, cta_deep_link, locales,
                                       platforms, audience, priority, starts_at, ends_at, status)
            VALUES (:id, 'it-ad', 'IMAGE', 'https://cdn.example.com/it.jpg', 'kovil://deals',
                    ARRAY[:locale], ARRAY[:platform], 'ALL', 0,
                    now() - interval '1 hour', now() + interval '1 day', 'ACTIVE')
            """)
        .param("id", id)
        .param("locale", locale)
        .param("platform", platform)
        .update();
    return id;
  }
}
