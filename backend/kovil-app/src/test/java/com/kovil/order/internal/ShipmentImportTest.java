package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.order.api.OrderDtos.SellerOrder;
import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ShipmentImportTest {

  private static final long SELLER = 7L;
  private static final UUID FIRST = UUID.fromString("00000000-0000-7000-8000-000000000001");
  private static final UUID SECOND = UUID.fromString("00000000-0000-7000-8000-000000000002");

  private final SellerOrderService orders = mock(SellerOrderService.class);
  private final ShipmentImport imports = new ShipmentImport(orders);

  @Test
  void savesValidRowsAndReportsRefusedOnesInOrder() {
    when(orders.markShipped(eq(SELLER), eq(FIRST), any())).thenReturn(mock(SellerOrder.class));
    when(orders.markShipped(eq(SELLER), eq(SECOND), any()))
        .thenThrow(
            new ApiException(
                HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "not found"));

    var result =
        imports.importCsv(
            SELLER,
            "﻿sellerOrderId,carrierCode,trackingNo\n"
                + FIRST
                + ",CJ_LOGISTICS,1234-5678\n"
                + SECOND
                + ",HANJIN,0012\n");

    assertThat(result.rows()).hasSize(2);
    assertThat(result.rows().get(0).saved()).isTrue();
    assertThat(result.rows().get(0).row()).isEqualTo(1);
    assertThat(result.rows().get(1).saved()).isFalse();
    assertThat(result.rows().get(1).reason()).isEqualTo("not found");
  }

  @Test
  void rowWithWrongColumnCountOrBadIdIsRefusedWithoutCallingService() {
    var result = imports.importCsv(SELLER, "CJ_LOGISTICS,1234-5678\nnot-a-uuid,HANJIN,1234-5678\n");

    assertThat(result.rows().get(0).reason()).startsWith("Expected sellerOrderId");
    assertThat(result.rows().get(1).reason()).isEqualTo("sellerOrderId is not a valid id");
  }

  @Test
  void emptyCsvIsRejected() {
    assertThatThrownBy(() -> imports.importCsv(SELLER, "  \n")).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> imports.importCsv(SELLER, "sellerOrderId,carrierCode,trackingNo\n"))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void moreThanMaxRowsIsRejected() {
    var csv = new StringBuilder();
    for (int i = 0; i <= ShipmentImport.MAX_ROWS; i++) {
      csv.append(FIRST).append(",HANJIN,1234-5678\n");
    }
    assertThatThrownBy(() -> imports.importCsv(SELLER, csv.toString()))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void rowsPassTheServiceRequestUnchanged() {
    imports.importCsv(SELLER, FIRST + " , cj_logistics , 1234-5678 ");

    org.mockito.Mockito.verify(orders)
        .markShipped(SELLER, FIRST, new ShipmentRequest("cj_logistics", "1234-5678"));
  }
}
