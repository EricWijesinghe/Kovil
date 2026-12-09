package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaPurpose;
import com.kovil.payment.api.PaymentApi;
import com.kovil.returns.api.ReturnDtos.CreateReturnRequest;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnReason;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Defect and wrong-item claims need READY, buyer-owned RETURN uploads; other reasons need none. */
class ReturnServicePhotoTest {

  private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");
  private static final UUID ORDER = UUID.fromString("0190a000-0000-7000-8000-000000000021");
  private static final UUID LINE = UUID.fromString("0190a000-0000-7000-8000-000000000022");
  private static final UUID SELLER_ORDER = UUID.fromString("0190a000-0000-7000-8000-000000000023");
  private static final long BUYER = 1L;

  private ReturnRepository repo;
  private MediaApi media;
  private ReturnService service;

  @BeforeEach
  void setUp() {
    repo = mock(ReturnRepository.class);
    media = mock(MediaApi.class);
    PaymentApi payments = mock(PaymentApi.class);
    FieldCipher cipher = mock(FieldCipher.class);
    service = new ReturnService(repo, payments, media, cipher, Clock.fixed(NOW, ZoneOffset.UTC));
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
  }

  @Test
  void defectiveClaimWithoutPhotoIsRejectedBeforeAnyCheck() {
    assertThatThrownBy(
            () -> service.request(BUYER, ORDER, request(ReturnReason.DEFECTIVE, List.of())))
        .isInstanceOfSatisfying(
            ApiException.class, ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
    verify(media, never()).requireReadyOwned(anyLong(), any(), any());
    verify(repo, never()).insert(any());
  }

  @Test
  void photosMustBeReadyUploadsOfTheBuyerForReturnPurpose() {
    UUID photo = UUID.randomUUID();
    doThrow(
            new ApiException(
                org.springframework.http.HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "x"))
        .when(media)
        .requireReadyOwned(BUYER, MediaPurpose.RETURN, List.of(photo));

    assertThatThrownBy(
            () -> service.request(BUYER, ORDER, request(ReturnReason.WRONG_ITEM, List.of(photo))))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insert(any());
  }

  @Test
  void verifiedPhotosAreStoredAsMediaIds() {
    UUID photo = UUID.randomUUID();

    assertThatThrownBy(
            () -> service.request(BUYER, ORDER, request(ReturnReason.DEFECTIVE, List.of(photo))))
        .isInstanceOf(ApiException.class); // reload after insert finds no row in this unit test

    verify(media).requireReadyOwned(eq(BUYER), eq(MediaPurpose.RETURN), eq(List.of(photo)));
    verify(repo).insertPhotos(any(), eq(List.of(photo)));
  }

  @Test
  void changeOfMindSkipsMediaCheckWhenNoPhotos() {
    assertThatThrownBy(
            () -> service.request(BUYER, ORDER, request(ReturnReason.CHANGED_MIND, List.of())))
        .isInstanceOf(ApiException.class);
    verify(media, never()).requireReadyOwned(anyLong(), any(), any());
    verify(repo).insert(any());
  }

  private static CreateReturnRequest request(ReturnReason reason, List<UUID> photos) {
    return new CreateReturnRequest(
        LINE, ReturnKind.RETURN, reason, "Waist is too tight", 1, null, photos, null);
  }
}
