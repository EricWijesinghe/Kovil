package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnReason;
import com.kovil.returns.api.ReturnStatus;
import com.kovil.seller.api.SellerApi;
import com.kovil.seller.api.SellerReturnTerms;
import com.kovil.shared.web.ApiException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class SellerReturnServiceApproveTest {

  private static final long SELLER = 7L;
  private static final UUID ID = UUID.randomUUID();

  private final ReturnRepository repo = mock(ReturnRepository.class);
  private final SellerApi sellers = mock(SellerApi.class);
  private final SellerReturnService service =
      new SellerReturnService(
          repo,
          sellers,
          mock(ApplicationEventPublisher.class),
          mock(com.kovil.timedeal.api.TimeDealApi.class),
          mock(ReturnQuoteService.class),
          mock(com.kovil.address.api.CourierAddressPort.class),
          mock(com.kovil.shared.crypto.FieldCipher.class),
          java.time.Clock.systemUTC());

  @Test
  void approveSnapshotsSellerReturnAddressAndFee() {
    when(repo.lockForSeller(ID, SELLER))
        .thenReturn(Optional.of(row(ReturnStatus.REQUESTED)))
        .thenReturn(Optional.of(row(ReturnStatus.APPROVED)));
    when(sellers.returnTermsOf(SELLER))
        .thenReturn(Optional.of(new SellerReturnTerms("서울시 강남구 테헤란로 1", 3_000L)));

    service.approve(SELLER, ID);

    verify(repo).update(eq(ID), eq(ReturnUpdate.approved("서울시 강남구 테헤란로 1", 3_000L)));
  }

  @Test
  void approveWithoutReturnAddressIsRejectedAndNothingChanges() {
    when(repo.lockForSeller(ID, SELLER)).thenReturn(Optional.of(row(ReturnStatus.REQUESTED)));
    when(sellers.returnTermsOf(SELLER)).thenReturn(Optional.of(new SellerReturnTerms("  ", 0L)));

    assertThatThrownBy(() -> service.approve(SELLER, ID)).isInstanceOf(ApiException.class);

    verify(repo, never()).update(any(), any());
  }

  @Test
  void approveWithoutStoreSettingsIsRejected() {
    when(repo.lockForSeller(ID, SELLER)).thenReturn(Optional.of(row(ReturnStatus.REQUESTED)));
    when(sellers.returnTermsOf(SELLER)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.approve(SELLER, ID)).isInstanceOf(ApiException.class);
    verify(repo, never()).update(any(), any());
  }

  @Test
  void approvedUpdateKeepsOtherFieldsNull() {
    ReturnUpdate u = ReturnUpdate.approved("addr", 0L);

    assertThat(u.status()).isEqualTo(ReturnStatus.APPROVED);
    assertThat(u.rejectReason()).isNull();
    assertThat(u.pickupCarrier()).isNull();
    assertThat(u.returnFeeKrw()).isZero();
    assertThat(
            new ReturnUpdate(ReturnStatus.REJECTED, "r", null, null, null, null, null)
                .returnAddress())
        .isNull();
  }

  private static ReturnRow row(ReturnStatus status) {
    return new ReturnRow(
        ID,
        UUID.randomUUID(),
        UUID.randomUUID(),
        UUID.randomUUID(),
        1L,
        SELLER,
        ReturnKind.RETURN,
        ReturnReason.CHANGED_MIND,
        1,
        null,
        status,
        null,
        null,
        null,
        null,
        Instant.EPOCH,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null);
  }
}
