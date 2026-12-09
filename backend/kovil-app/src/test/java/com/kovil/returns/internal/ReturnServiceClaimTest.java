package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.payment.api.PaymentApi;
import com.kovil.returns.api.ReturnDtos.ReturnView;
import com.kovil.returns.api.ReturnHelpRequested;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnReason;
import com.kovil.returns.api.ReturnStatus;
import com.kovil.seller.api.SellerReturnAddressQuery;
import com.kovil.shared.crypto.FieldCipher;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.kovil.media.api.MediaApi;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

/**
 * Return address is shown only when approved; a help request raises the claim-help event once per
 * call.
 */
class ReturnServiceClaimTest {

  private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");
  private static final long BUYER = 1L;
  private static final long SELLER = 3L;
  private static final UUID RETURN_ID = UUID.fromString("0190a000-0000-7000-8000-000000000021");
  private static final String ADDRESS = "서울 성동구 성수로 77 3층 반품팀";

  private ReturnRepository repo;
  private SellerReturnAddressQuery addresses;
  private ApplicationEventPublisher events;
  private ReturnService service;

  @BeforeEach
  void setUp() {
    repo = mock(ReturnRepository.class);
    addresses = mock(SellerReturnAddressQuery.class);
    events = mock(ApplicationEventPublisher.class);
    service =
        new ReturnService(
            repo,
            mock(PaymentApi.class),
            mock(FieldCipher.class),
            Clock.fixed(NOW, ZoneOffset.UTC),
            mock(MediaApi.class),
            addresses,
            events);
    when(addresses.returnAddressOf(SELLER)).thenReturn(Optional.of(ADDRESS));
  }

  @Test
  void approvedReturnExposesSellerReturnAddress() {
    when(repo.findForBuyer(RETURN_ID, BUYER)).thenReturn(Optional.of(row(ReturnStatus.APPROVED)));

    ReturnView view = service.get(BUYER, RETURN_ID);

    assertThat(view.returnAddress()).isEqualTo(ADDRESS);
  }

  @Test
  void addressIsHiddenBeforeApproval() {
    when(repo.findForBuyer(RETURN_ID, BUYER)).thenReturn(Optional.of(row(ReturnStatus.REQUESTED)));

    ReturnView view = service.get(BUYER, RETURN_ID);

    assertThat(view.returnAddress()).isNull();
  }

  @Test
  void helpRequestPublishesEventForChatEscalation() {
    when(repo.findForBuyer(RETURN_ID, BUYER)).thenReturn(Optional.of(row(ReturnStatus.REJECTED)));

    service.requestHelp(BUYER, RETURN_ID);

    ArgumentCaptor<ReturnHelpRequested> captor = ArgumentCaptor.forClass(ReturnHelpRequested.class);
    verify(events).publishEvent(captor.capture());
    assertThat(captor.getValue()).isEqualTo(new ReturnHelpRequested(RETURN_ID, BUYER, SELLER, NOW));
    verify(repo).markHelpRequested(RETURN_ID, NOW);
  }

  private static ReturnRow row(ReturnStatus status) {
    return new ReturnRow(
        RETURN_ID,
        UUID.randomUUID(),
        UUID.randomUUID(),
        UUID.randomUUID(),
        BUYER,
        SELLER,
        ReturnKind.RETURN,
        ReturnReason.SIZE_MISMATCH,
        1,
        null,
        status,
        (CarrierCode) null,
        null,
        null,
        null,
        NOW,
        null,
        status == ReturnStatus.REJECTED ? "Worn item" : null,
        null);
  }
}
