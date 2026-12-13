package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.seller.api.SellerDtos.Address;
import com.kovil.seller.api.SellerDtos.ApplicationDraft;
import com.kovil.seller.api.SellerRequestSubmitted;
import com.kovil.shared.crypto.BlindIndex;
import com.kovil.shared.crypto.CryptoProperties;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.crypto.LocalDataKeyProvider;
import com.kovil.shared.web.ApiException;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class SellerApplyEventTest {

  private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
  private static final long USER = 7L;
  private static final UUID APP_ID = UUID.fromString("018f0000-0000-7000-8000-000000000001");

  private SellerRepository repo;
  private ApplicationEventPublisher events;
  private SellerService service;

  @BeforeEach
  void setUp() {
    repo = mock(SellerRepository.class);
    events = mock(ApplicationEventPublisher.class);
    CryptoProperties props = new CryptoProperties(KEY, KEY);
    SellerCrypto crypto =
        new SellerCrypto(new FieldCipher(new LocalDataKeyProvider(props)), new BlindIndex(props));
    service =
        new SellerService(
            repo, crypto, events, mock(StoreSettingsRepository.class), mock(AuditWriter.class));
  }

  @Test
  void applyPublishesSellerRequestSubmittedWithApplicationId() {
    when(repo.findLatestByUser(USER)).thenReturn(Optional.of(row()));

    service.apply(USER, draft());

    verify(events).publishEvent(new SellerRequestSubmitted(APP_ID, USER));
  }

  @Test
  void rejectedApplyPublishesNothing() {
    when(repo.profileExistsForUser(USER)).thenReturn(true);

    assertThatThrownBy(() -> service.apply(USER, draft())).isInstanceOf(ApiException.class);

    verify(events, never()).publishEvent(any(SellerRequestSubmitted.class));
  }

  @Test
  void aStillRejectedDocumentBlocksReapplying() {
    when(repo.hasRejectedDocument(USER)).thenReturn(true);

    assertThatThrownBy(() -> service.apply(USER, draft()))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> assertThat(e.code()).isEqualTo(SellerErrors.DOCUMENT_REJECTED));

    verify(repo, never()).insertApplication(any());
    verify(events, never()).publishEvent(any(SellerRequestSubmitted.class));
  }

  private static ApplicationRow row() {
    Instant now = Instant.parse("2026-12-08T00:00:00Z");
    return new ApplicationRow(1L, APP_ID, SellerApplicationStatus.REQUESTED, null, now, now, null);
  }

  private static ApplicationDraft draft() {
    return new ApplicationDraft(
        "CORP",
        "Kovil Shop",
        "1248100998",
        null,
        "Hong Gil-dong",
        "010-0000-0000",
        new Address("Teheran-ro 1", "2F", "06234"));
  }
}
