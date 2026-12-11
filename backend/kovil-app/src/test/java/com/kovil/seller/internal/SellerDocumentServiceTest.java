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
import com.kovil.seller.internal.SellerRepository.DocumentRow;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.web.ApiException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SellerDocumentServiceTest {

  private final SellerRepository repo = mock(SellerRepository.class);
  private final MediaApi media = mock(MediaApi.class);
  private final SellerDocumentService service = new SellerDocumentService(repo, media);
  private final UUID mediaId = UUID.randomUUID();

  private static ApplicationRow appWith(SellerApplicationStatus status) {
    ApplicationRow row = mock(ApplicationRow.class);
    SellerFields fields = mock(SellerFields.class);
    when(row.status()).thenReturn(status);
    when(row.fields()).thenReturn(fields);
    when(fields.userId()).thenReturn(7L);
    return row;
  }

  private static ApiException apiError(Runnable call) {
    try {
      call.run();
    } catch (ApiException e) {
      return e;
    }
    throw new AssertionError("expected ApiException");
  }

  @Test
  void attachesReadyOwnedUploadToOpenApplication() {
    ApplicationRow app = appWith(SellerApplicationStatus.VERIFYING);
    when(repo.findLatestByUser(7L)).thenReturn(Optional.of(app));

    service.attach(7L, "BUSINESS_REG", mediaId);

    verify(media).requireReadyOwned(7L, MediaPurpose.SELLER_DOC, List.of(mediaId));
    verify(repo).upsertDocument(7L, "BUSINESS_REG", mediaId);
  }

  @Test
  void rejectedApplicantCanReplaceDocumentsInPlace() {
    ApplicationRow app = appWith(SellerApplicationStatus.REJECTED);
    when(repo.findLatestByUser(7L)).thenReturn(Optional.of(app));

    service.attach(7L, "SALES_REG", mediaId);

    verify(repo).upsertDocument(7L, "SALES_REG", mediaId);
  }

  @Test
  void rejectsUnknownDocumentType() {
    assertThatThrownBy(() -> service.attach(7L, "PASSPORT", mediaId))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).upsertDocument(anyLong(), any(), any());
  }

  @Test
  void requiresAnOpenOrRejectedApplication() {
    when(repo.findLatestByUser(7L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.attach(7L, "SALES_REG", mediaId))
        .isInstanceOf(ApiException.class)
        .satisfies(
            e -> assertThat(((ApiException) e).code()).isEqualTo(SellerErrors.NO_OPEN_APPLICATION));
    verify(media, never()).requireReadyOwned(anyLong(), any(), any());
  }

  @Test
  void approvedApplicantCannotChangeDocuments() {
    ApplicationRow app = appWith(SellerApplicationStatus.APPROVED);
    when(repo.findLatestByUser(7L)).thenReturn(Optional.of(app));

    assertThatThrownBy(() -> service.attach(7L, "SALES_REG", mediaId))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).upsertDocument(anyLong(), any(), any());
  }

  @Test
  void foreignOrUnreadyMediaIsNotRecorded() {
    ApplicationRow app = appWith(SellerApplicationStatus.REQUESTED);
    when(repo.findLatestByUser(7L)).thenReturn(Optional.of(app));
    org.mockito.Mockito.doThrow(
            new ProblemException(org.springframework.http.HttpStatus.NOT_FOUND, "NOT_FOUND", "x"))
        .when(media)
        .requireReadyOwned(eq(7L), eq(MediaPurpose.SELLER_DOC), any());

    assertThatThrownBy(() -> service.attach(7L, "SALES_REG", mediaId))
        .isInstanceOf(ProblemException.class);
    verify(repo, never()).upsertDocument(anyLong(), any(), any());
  }

  @Test
  void adminRejectionStoresTheReasonOnOpenApplicationDocument() {
    UUID appId = UUID.randomUUID();
    ApplicationRow app = appWith(SellerApplicationStatus.VERIFYING);
    when(repo.lockByPublicId(appId)).thenReturn(Optional.of(app));
    when(repo.rejectDocument(7L, "BUSINESS_REG", "Blurry scan")).thenReturn(true);

    service.rejectDocument(appId, "BUSINESS_REG", "  Blurry scan  ");

    verify(repo).rejectDocument(7L, "BUSINESS_REG", "Blurry scan");
  }

  @Test
  void adminRejectionNeedsAReasonAndAnOpenApplication() {
    UUID appId = UUID.randomUUID();
    ApplicationRow app = appWith(SellerApplicationStatus.APPROVED);
    when(repo.lockByPublicId(appId)).thenReturn(Optional.of(app));

    assertThatThrownBy(() -> service.rejectDocument(appId, "BUSINESS_REG", "reason"))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> service.rejectDocument(appId, "BUSINESS_REG", "   "))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).rejectDocument(anyLong(), any(), any());
  }

  @Test
  void adminRejectionOfMissingDocumentIsNotFound() {
    UUID appId = UUID.randomUUID();
    ApplicationRow app = appWith(SellerApplicationStatus.REQUESTED);
    when(repo.lockByPublicId(appId)).thenReturn(Optional.of(app));
    when(repo.rejectDocument(7L, "SALES_REG", "Wrong file")).thenReturn(false);

    ApiException e = apiError(() -> service.rejectDocument(appId, "SALES_REG", "Wrong file"));
    assertThat(e.code()).isEqualTo("NOT_FOUND");
  }

  @Test
  void applicantSeesEachDocumentWithItsRejectionReason() {
    when(repo.documentsOf(7L))
        .thenReturn(
            List.of(
                new DocumentRow("BUSINESS_REG", mediaId, "Blurry scan"),
                new DocumentRow("SALES_REG", mediaId, null)));

    var views = service.mine(7L);

    assertThat(views).hasSize(2);
    assertThat(views.get(0).rejectReason()).isEqualTo("Blurry scan");
    assertThat(views.get(1).rejectReason()).isNull();
  }
}
