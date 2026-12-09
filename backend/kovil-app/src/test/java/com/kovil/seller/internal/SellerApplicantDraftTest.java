package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.seller.api.SellerDtos.ApplicationView;
import com.kovil.shared.crypto.BlindIndex;
import com.kovil.shared.crypto.CryptoProperties;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.crypto.LocalDataKeyProvider;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class SellerApplicantDraftTest {

  private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
  private static final long USER = 7L;

  private final SellerRepository repo = mock(SellerRepository.class);
  private final SellerCrypto crypto = crypto();
  private final SellerService service =
      new SellerService(repo, crypto, mock(ApplicationEventPublisher.class));

  @Test
  void rejectedApplicationReturnsTheApplicantsOwnEntriesForResubmission() {
    when(repo.findLatestByUser(USER))
        .thenReturn(Optional.of(row(SellerApplicationStatus.REJECTED)));

    ApplicationView view = service.myApplication(USER);

    assertThat(view.status()).isEqualTo("REJECTED");
    assertThat(view.reviewNote()).isEqualTo("Seal copy does not match");
    assertThat(view.draft().displayName()).isEqualTo("Kovil Shop");
    assertThat(view.draft().regNo()).isEqualTo("1248100998");
    assertThat(view.draft().salesRegNo()).isEqualTo("2024-seoul-00123");
    assertThat(view.draft().address().road()).isEqualTo("Teheran-ro 1");
    assertThat(view.draft().address().postalCode()).isEqualTo("06234");
  }

  @Test
  void otherStatusesDoNotExposeTheDraft() {
    when(repo.findLatestByUser(USER))
        .thenReturn(Optional.of(row(SellerApplicationStatus.REQUESTED)));

    assertThat(service.myApplication(USER).draft()).isNull();
  }

  private ApplicationRow row(SellerApplicationStatus status) {
    Instant now = Instant.parse("2026-12-08T00:00:00Z");
    SealedIdentity identity =
        new SealedIdentity(
            crypto.seal("Hong Gil-dong"),
            crypto.seal("cs@kovil.test"),
            crypto.seal("Teheran-ro 1"),
            crypto.seal("2F"),
            crypto.seal("06234"));
    SellerFields fields =
        new SellerFields(
            UUID.randomUUID(),
            USER,
            "Kovil Shop",
            "CORP",
            crypto.seal("1248100998"),
            crypto.regNoBlindIndex("1248100998"),
            crypto.seal("2024-seoul-00123"),
            identity);
    return new ApplicationRow(
        1L, UUID.randomUUID(), status, "Seal copy does not match", now, now, fields);
  }

  private static SellerCrypto crypto() {
    CryptoProperties props = new CryptoProperties(KEY, KEY);
    return new SellerCrypto(
        new FieldCipher(new LocalDataKeyProvider(props)), new BlindIndex(props));
  }
}
