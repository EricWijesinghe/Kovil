package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.seller.api.SellerStoreDtos.StoreSettingsView;
import com.kovil.shared.crypto.BlindIndex;
import com.kovil.shared.crypto.CryptoProperties;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.crypto.LocalDataKeyProvider;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SellerIdentityPhoneTest {

  private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
  private static final long USER = 7L;

  private SellerRepository repo;
  private StoreSettingsRepository store;
  private SellerCrypto crypto;
  private SellerService service;

  @BeforeEach
  void setUp() {
    repo = mock(SellerRepository.class);
    store = mock(StoreSettingsRepository.class);
    CryptoProperties props = new CryptoProperties(KEY, KEY);
    crypto =
        new SellerCrypto(new FieldCipher(new LocalDataKeyProvider(props)), new BlindIndex(props));
    service =
        new SellerService(
            repo, crypto, event -> {}, store, mock(com.kovil.audit.AuditWriter.class));
  }

  @Test
  void identityCarriesSellerPhoneFromStoreSettings() {
    when(repo.findProfileByUser(USER)).thenReturn(Optional.of(profile()));
    when(store.find(USER)).thenReturn(Optional.of(settings("02-555-0100")));

    assertThat(service.identityOf(USER).orElseThrow().phone()).isEqualTo("02-555-0100");
  }

  @Test
  void identityPhoneIsEmptyWhenNoStoreSettingsExist() {
    when(repo.findProfileByUser(USER)).thenReturn(Optional.of(profile()));

    assertThat(service.identityOf(USER).orElseThrow().phone()).isEmpty();
  }

  private ProfileRow profile() {
    SealedIdentity identity =
        new SealedIdentity(
            crypto.seal("Hong Gil-dong"),
            crypto.seal("seller@example.com"),
            crypto.seal("Teheran-ro 1"),
            crypto.seal("2F"),
            crypto.seal("06234"));
    return new ProfileRow(
        USER,
        UUID.randomUUID(),
        "Kovil Shop",
        "CORP",
        crypto.seal("1248100998"),
        null,
        "APPROVED",
        "BASIC",
        "NONE",
        Instant.parse("2026-12-01T00:00:00Z"),
        identity);
  }

  private static StoreSettingsView settings(String phone) {
    return new StoreSettingsView("", "", 0L, null, "", 0L, phone, 2, null);
  }
}
