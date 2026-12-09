package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.media.api.MediaApi;
import com.kovil.payment.api.PaymentApi;
import com.kovil.payment.api.RefundAccountBody;
import com.kovil.returns.api.ReturnDtos.CreateReturnRequest;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnReason;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

/** The buyer's refund account is required for virtual-account orders and stored only sealed. */
class ReturnServiceRefundAccountTest {

  private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");
  private static final UUID ORDER = UUID.fromString("0190a000-0000-7000-8000-000000000011");
  private static final UUID LINE = UUID.fromString("0190a000-0000-7000-8000-000000000012");
  private static final UUID SELLER_ORDER = UUID.fromString("0190a000-0000-7000-8000-000000000013");
  private static final byte[] SEALED = {9, 8, 7};

  private ReturnRepository repo;
  private PaymentApi payments;
  private FieldCipher cipher;
  private ReturnService service;

  @BeforeEach
  void setUp() {
    repo = mock(ReturnRepository.class);
    payments = mock(PaymentApi.class);
    cipher = mock(FieldCipher.class);
    Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    service = new ReturnService(repo, payments, cipher, clock, mock(MediaApi.class));
    ReturnLine line =
        new ReturnLine(
            LINE,
            ORDER,
            SELLER_ORDER,
            7L,
            "DELIVERED",
            NOW.minus(Duration.ofDays(1)),
            3L,
            4L,
            20_000L,
            2);
    when(repo.findOwnedLine(anyLong(), any(), any())).thenReturn(Optional.of(line));
    when(cipher.encrypt(anyString())).thenReturn(SEALED);
  }

  @Test
  void virtualAccountOrderWithoutAccountIsRejectedBeforeInsert() {
    when(payments.refundAccountRequired(ORDER)).thenReturn(true);

    assertThatThrownBy(() -> service.request(1L, ORDER, request(null)))
        .isInstanceOf(ApiException.class)
        .extracting("status")
        .isEqualTo(HttpStatus.BAD_REQUEST);
    verify(repo, never()).insert(any());
  }

  @Test
  void virtualAccountOrderStoresTheAccountSealed() {
    when(payments.refundAccountRequired(ORDER)).thenReturn(true);

    assertThatThrownBy(() -> service.request(1L, ORDER, request(account())))
        .isInstanceOf(ApiException.class); // the reload after insert finds no row in this unit test

    ArgumentCaptor<NewReturn> captor = ArgumentCaptor.forClass(NewReturn.class);
    verify(repo).insert(captor.capture());
    assertThat(captor.getValue().refundAccountEnc()).isSameAs(SEALED);
  }

  @Test
  void cardOrderIgnoresAnyAccountAndStoresNone() {
    when(payments.refundAccountRequired(ORDER)).thenReturn(false);

    assertThatThrownBy(() -> service.request(1L, ORDER, request(account())))
        .isInstanceOf(ApiException.class);

    ArgumentCaptor<NewReturn> captor = ArgumentCaptor.forClass(NewReturn.class);
    verify(repo).insert(captor.capture());
    assertThat(captor.getValue().refundAccountEnc()).isNull();
  }

  @Test
  void claimStoresChangedMindReasonAndTheBuyersNote() {
    when(payments.refundAccountRequired(ORDER)).thenReturn(false);

    assertThatThrownBy(
            () -> service.request(1L, ORDER, reasonRequest(ReturnReason.CHANGED_MIND, "Too big")))
        .isInstanceOf(ApiException.class);

    ArgumentCaptor<NewReturn> captor = ArgumentCaptor.forClass(NewReturn.class);
    verify(repo).insert(captor.capture());
    assertThat(captor.getValue().reason()).isEqualTo(ReturnReason.CHANGED_MIND);
    assertThat(captor.getValue().note()).isEqualTo("Too big");
  }

  @Test
  void arrivedLateNeedsNoPhotoAndIsStored() {
    when(payments.refundAccountRequired(ORDER)).thenReturn(false);

    assertThatThrownBy(
            () -> service.request(1L, ORDER, reasonRequest(ReturnReason.ARRIVED_LATE, null)))
        .isInstanceOf(ApiException.class);

    ArgumentCaptor<NewReturn> captor = ArgumentCaptor.forClass(NewReturn.class);
    verify(repo).insert(captor.capture());
    assertThat(captor.getValue().reason()).isEqualTo(ReturnReason.ARRIVED_LATE);
  }

  private static CreateReturnRequest reasonRequest(ReturnReason reason, String note) {
    return new CreateReturnRequest(LINE, ReturnKind.RETURN, reason, note, 1, null, List.of(), null);
  }

  private static RefundAccountBody account() {
    return new RefundAccountBody("088", "1101234567890", "Kim Minsu");
  }

  private static CreateReturnRequest request(RefundAccountBody account) {
    return new CreateReturnRequest(
        LINE, ReturnKind.RETURN, ReturnReason.SIZE_MISMATCH, null, 1, null, List.of(), account);
  }
}
