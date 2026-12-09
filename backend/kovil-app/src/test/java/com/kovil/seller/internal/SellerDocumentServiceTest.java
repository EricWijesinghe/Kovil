package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaPurpose;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.web.ApiException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SellerDocumentServiceTest {

  private final SellerRepository repo = mock(SellerRepository.class);
  private final MediaApi media = mock(MediaApi.class);
  private final SellerDocumentService service = new SellerDocumentService(repo, media);
  private final UUID mediaId = UUID.randomUUID();

  @Test
  void attachesReadyOwnedUploadToOpenApplication() {
    when(repo.findLatestByUser(7L)).thenReturn(Optional.of(row(SellerApplicationStatus.REQUESTED)));

    service.attach(7L, "BUSINESS_REG", mediaId);

    verify(media).requireReadyOwned(7L, MediaPurpose.SELLER_DOC, List.of(mediaId));
    verify(repo).upsertDocument(7L, "BUSINESS_REG", mediaId);
  }

  @Test
  void rejectsUnknownDocumentType() {
    assertThatThrownBy(() -> service.attach(7L, "PASSPORT", mediaId))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).upsertDocument(anyLong(), any(), any());
  }

  @Test
  void acceptsCorrectedDocumentsWhileApplicationIsRejected() {
    when(repo.findLatestByUser(7L)).thenReturn(Optional.of(row(SellerApplicationStatus.REJECTED)));

    service.attach(7L, "SALES_REG", mediaId);

    verify(repo).upsertDocument(7L, "SALES_REG", mediaId);
  }

  @Test
  void requiresAnOpenApplication() {
    when(repo.findLatestByUser(7L)).thenReturn(Optional.of(row(SellerApplicationStatus.APPROVED)));

    assertThatThrownBy(() -> service.attach(7L, "SALES_REG", mediaId))
        .isInstanceOf(ApiException.class)
        .satisfies(
            e -> assertThat(((ApiException) e).code()).isEqualTo(SellerErrors.NO_OPEN_APPLICATION));
    verify(media, never()).requireReadyOwned(anyLong(), any(), any());
  }

  @Test
  void foreignOrUnreadyMediaIsNotRecorded() {
    when(repo.findLatestByUser(7L)).thenReturn(Optional.of(row(SellerApplicationStatus.REQUESTED)));
    org.mockito.Mockito.doThrow(
            new ProblemException(org.springframework.http.HttpStatus.NOT_FOUND, "NOT_FOUND", "x"))
        .when(media)
        .requireReadyOwned(eq(7L), eq(MediaPurpose.SELLER_DOC), any());

    assertThatThrownBy(() -> service.attach(7L, "SALES_REG", mediaId))
        .isInstanceOf(ProblemException.class);
    verify(repo, never()).upsertDocument(anyLong(), any(), any());
  }

  private static ApplicationRow row(SellerApplicationStatus status) {
    Instant now = Instant.parse("2026-12-08T00:00:00Z");
    return new ApplicationRow(1L, UUID.randomUUID(), status, null, now, now, null);
  }
}
