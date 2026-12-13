package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.kovil.seller.api.SellerDtos.Address;
import com.kovil.seller.api.SellerDtos.ApplicationDraft;
import com.kovil.seller.api.SellerDtos.ApplicationView;
import com.kovil.shared.crypto.BlindIndex;
import com.kovil.shared.crypto.CryptoProperties;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.crypto.LocalDataKeyProvider;
import com.kovil.testing.PostgresIntegrationTest;
import com.kovil.trust.api.TrustStatus;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicLong;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Proves seller PII is ciphertext at rest and the reg-no blind index works. */
class SellerIdentityIT extends PostgresIntegrationTest {

  private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
  private static final String REG_NO = "1248100998";
  private static final String REPRESENTATIVE = "Hong Gil-dong";
  private static final AtomicLong PHONE_SEQ = new AtomicLong();

  private static JdbcClient jdbc;
  private static SellerRepository repo;
  private static SellerCrypto crypto;
  private static SellerService service;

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
    CryptoProperties props = new CryptoProperties(KEY, KEY);
    crypto =
        new SellerCrypto(new FieldCipher(new LocalDataKeyProvider(props)), new BlindIndex(props));
    repo = new SellerRepository(jdbc);
    service =
        new SellerService(
            repo,
            crypto,
            event -> {},
            mock(TrustStatus.class),
            mock(StoreSettingsRepository.class),
            mock(com.kovil.audit.AuditWriter.class));
  }

  @Test
  void regNoAndRepresentativeAreCiphertextAtRest() {
    long user = insertUser();
    service.apply(user, draft());

    byte[] regNoEnc =
        jdbc.sql("SELECT reg_no_enc FROM seller_application WHERE user_id = :u")
            .param("u", user)
            .query(byte[].class)
            .single();
    byte[] repEnc =
        jdbc.sql("SELECT representative_enc FROM seller_application WHERE user_id = :u")
            .param("u", user)
            .query(byte[].class)
            .single();

    assertThat(new String(regNoEnc, StandardCharsets.ISO_8859_1)).doesNotContain(REG_NO);
    assertThat(new String(repEnc, StandardCharsets.ISO_8859_1)).doesNotContain(REPRESENTATIVE);
    assertThat(crypto.open(regNoEnc)).isEqualTo(REG_NO);
  }

  @Test
  void blindIndexFindsApprovedProfileByRegNo() {
    long user = insertUser();
    ApplicationView app = service.apply(user, draft());
    assertThat(repo.profileExistsForRegNo(crypto.regNoBlindIndex(REG_NO))).isFalse();

    service.approve(app.id(), insertUser());

    assertThat(repo.profileExistsForRegNo(crypto.regNoBlindIndex(REG_NO))).isTrue();
    assertThat(repo.profileExistsForRegNo(crypto.regNoBlindIndex("0000000000"))).isFalse();
  }

  private static ApplicationDraft draft() {
    return new ApplicationDraft(
        "CORP",
        "Kovil Shop",
        REG_NO,
        null,
        REPRESENTATIVE,
        "010-0000-0000",
        new Address("Teheran-ro 1", "2F", "06234"));
  }

  private static long insertUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", String.format("+82109%08d", PHONE_SEQ.incrementAndGet()))
        .query(Long.class)
        .single();
  }
}
