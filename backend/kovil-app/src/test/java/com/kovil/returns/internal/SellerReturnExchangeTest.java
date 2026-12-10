package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.returns.api.ReturnDtos.InspectionRequest;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnReason;
import com.kovil.returns.api.ReturnStatus;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.web.ApiException;
import com.kovil.shipping.api.ShipmentApi;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/** A passed EXCHANGE sends the replacement waybill: registered for tracking and announced. */
class SellerReturnExchangeTest {

  private static final long SELLER = 10L;
  private static final long BUYER = 7L;
  private static final String WAYBILL = "6893120455217";
  private final ReturnRepository repo = mock(ReturnRepository.class);
  private final ShipmentApi shipments = mock(ShipmentApi.class);
  private final NotifyApi notify = mock(NotifyApi.class);
  private final SellerReturnService service =
      new SellerReturnService(
          repo,
          mock(ApplicationEventPublisher.class),
          mock(com.kovil.timedeal.api.TimeDealApi.class),
          mock(ReturnQuoteService.class),
          mock(com.kovil.address.api.CourierAddressPort.class),
          mock(FieldCipher.class),
          Clock.systemUTC(),
          shipments,
          notify);
  private final UUID returnId = UUID.randomUUID();
  private final UUID orderId = UUID.randomUUID();
  private final UUID sellerOrderId = UUID.randomUUID();

  @Test
  void passedExchangeRegistersReplacementWaybillAndNotifiesBuyer() {
    stubReceivedExchange();

    service.inspect(
        SELLER, returnId, new InspectionRequest(true, null, CarrierCode.CJ_LOGISTICS, WAYBILL));

    verify(repo).insertReplacementLine(any(), anyLong(), anyInt());
    verify(shipments).register(sellerOrderId, CarrierCode.CJ_LOGISTICS, WAYBILL);
    verify(notify)
        .enqueue(
            eq(BUYER),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.EXCHANGE_SHIPPED),
            eq(
                Map.of(
                    "orderNo",
                    orderId.toString(),
                    "carrier",
                    "CJ Logistics",
                    "trackingNo",
                    WAYBILL)));
  }

  @Test
  void passedExchangeWithoutWaybillIsRejectedBeforeAnyWrite() {
    stubReceivedExchange();

    assertThatThrownBy(
            () -> service.inspect(SELLER, returnId, new InspectionRequest(true, null, null, null)))
        .isInstanceOf(ApiException.class);

    verify(repo, never()).insertReplacementLine(any(), anyLong(), anyInt());
    verify(shipments, never()).register(any(), any(), any());
  }

  @Test
  void failedInspectionSendsNoWaybill() {
    stubReceivedExchange();

    service.inspect(SELLER, returnId, new InspectionRequest(false, "damaged", null, null));

    verify(shipments, never()).register(any(), any(), any());
    verify(notify, never()).enqueue(anyLong(), any(), any(), any());
  }

  private void stubReceivedExchange() {
    ReturnRow row =
        new ReturnRow(
            returnId,
            orderId,
            sellerOrderId,
            UUID.randomUUID(),
            BUYER,
            SELLER,
            ReturnKind.EXCHANGE,
            ReturnReason.SIZE_MISMATCH,
            1,
            99L,
            ReturnStatus.RECEIVED,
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
            null);
    when(repo.lockForSeller(eq(returnId), eq(SELLER))).thenReturn(Optional.of(row));
    when(repo.insertReplacementLine(any(), anyLong(), anyInt())).thenReturn(UUID.randomUUID());
  }
}
