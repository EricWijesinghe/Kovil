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

class SellerReturnServiceApproveTest {

  private static final long SELLER = 7L;
  private static final UUID ID = UUID.randomUUID();

  private final ReturnRepository repo = mock(ReturnRepository.class);
  private static final Instant NOW = Instant.parse("2027-03-01T01:00:00Z");

  private final SellerApi sellers = mock(SellerApi.class);
  private final ReturnRefunder refunder = mock(ReturnRefunder.class);
  private final SellerReturnService service =
      new SellerReturnService(
          repo,
          sellers,
          refunder,
          mock(com.kovil.address.api.CourierAddressPort.class),
          java.time.Clock.fixed(NOW, java.time.ZoneOffset.UTC));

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
  void receiveStampsTheArrivalThatStartsTheAutoRefundClock() {
    when(repo.lockForSeller(ID, SELLER))
        .thenReturn(Optional.of(row(ReturnStatus.PICKUP_SCHEDULED)))
        .thenReturn(Optional.of(row(ReturnStatus.RECEIVED)));

    service.receive(SELLER, ID);

    verify(repo).markReceived(ID, NOW);
  }

  @Test
  void passedReturnInspectionRunsTheSharedRefundPath() {
    ReturnRow received = row(ReturnStatus.RECEIVED);
    when(repo.lockForSeller(ID, SELLER))
        .thenReturn(Optional.of(received))
        .thenReturn(Optional.of(row(ReturnStatus.COMPLETED)));

    service.inspect(SELLER, ID, new com.kovil.returns.api.ReturnDtos.InspectionRequest(true, "ok"));

    verify(refunder).refund(received, "ok");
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
        null);
  }
}
