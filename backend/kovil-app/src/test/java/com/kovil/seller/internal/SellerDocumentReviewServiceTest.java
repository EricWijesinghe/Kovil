package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.seller.api.SellerDtos.AdminApplicationView;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class SellerDocumentReviewServiceTest {

  private static final long APPLICANT = 7L;
  private static final long REVIEWER = 99L;
  private static final Actor ACTOR = new Actor(REVIEWER, Set.of(Role.ADMIN));

  private final SellerRepository repo = mock(SellerRepository.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final SellerService views = mock(SellerService.class);
  private final SellerDocumentReviewService service =
      new SellerDocumentReviewService(repo, audit, views);
  private final UUID appId = UUID.randomUUID();

  @Test
  void rejectingADocumentRejectsTheOpenApplicationAndAudits() {
    ApplicationRow open = row(1L, SellerApplicationStatus.VERIFYING);
    when(repo.lockByPublicId(appId)).thenReturn(Optional.of(open));
    when(repo.rejectDocument(APPLICANT, "SALES_REG", "상호가 달라요", REVIEWER)).thenReturn(true);
    AdminApplicationView view = mock(AdminApplicationView.class);
    when(views.adminApplicationView(any())).thenReturn(view);

    AdminApplicationView result = service.reject(ACTOR, appId, "SALES_REG", "  상호가 달라요 ");

    assertThat(result).isSameAs(view);
    verify(repo).updateApplicationStatus(1L, SellerApplicationStatus.REJECTED, REVIEWER, "상호가 달라요");
    ArgumentCaptor<AuditEvent> event = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(event.capture());
    assertThat(event.getValue().action()).isEqualTo("seller.document.reject");
    assertThat(event.getValue().actorId()).isEqualTo(REVIEWER);
    assertThat(event.getValue().actorRole()).isEqualTo(Role.ADMIN);
    assertThat(event.getValue().targetType()).isEqualTo("seller_application");
    assertThat(event.getValue().targetId()).isEqualTo(appId.toString());
    assertThat(event.getValue().after()).contains("SALES_REG").doesNotContain("상호");
  }

  @Test
  void requestedApplicationPassesThroughVerifying() {
    ApplicationRow row1 = row(1L, SellerApplicationStatus.REQUESTED);
    when(repo.lockByPublicId(appId)).thenReturn(Optional.of(row1));
    when(repo.rejectDocument(anyLong(), anyString(), anyString(), anyLong())).thenReturn(true);

    service.reject(ACTOR, appId, "BUSINESS_REG", "흐려요");

    verify(repo).updateApplicationStatus(1L, SellerApplicationStatus.REJECTED, REVIEWER, "흐려요");
  }

  @Test
  void latestRejectedApplicationTakesAnotherDocumentRejectionWithoutStatusChange() {
    ApplicationRow rejected = row(5L, SellerApplicationStatus.REJECTED);
    when(repo.lockByPublicId(appId)).thenReturn(Optional.of(rejected));
    when(repo.findLatestByUser(APPLICANT)).thenReturn(Optional.of(rejected));
    when(repo.rejectDocument(APPLICANT, "BUSINESS_REG", "흐려요", REVIEWER)).thenReturn(true);

    service.reject(ACTOR, appId, "BUSINESS_REG", "흐려요");

    verify(repo, never()).updateApplicationStatus(anyLong(), any(), anyLong(), any());
    verify(audit).append(any());
  }

  @Test
  void olderRejectedApplicationIsAConflict() {
    ApplicationRow row2 = row(5L, SellerApplicationStatus.REJECTED);
    when(repo.lockByPublicId(appId)).thenReturn(Optional.of(row2));
    ApplicationRow row3 = row(6L, SellerApplicationStatus.VERIFYING);
    when(repo.findLatestByUser(APPLICANT)).thenReturn(Optional.of(row3));

    assertThatThrownBy(() -> service.reject(ACTOR, appId, "BUSINESS_REG", "흐려요"))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status().value()).isEqualTo(409));
    verify(repo, never()).rejectDocument(anyLong(), any(), any(), anyLong());
  }

  @Test
  void approvedApplicationIsAConflict() {
    ApplicationRow row4 = row(1L, SellerApplicationStatus.APPROVED);
    when(repo.lockByPublicId(appId)).thenReturn(Optional.of(row4));

    assertThatThrownBy(() -> service.reject(ACTOR, appId, "BUSINESS_REG", "흐려요"))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status().value()).isEqualTo(409));
    verify(audit, never()).append(any());
  }

  @Test
  void missingDocumentIsNotFoundAndChangesNothing() {
    ApplicationRow row5 = row(1L, SellerApplicationStatus.VERIFYING);
    when(repo.lockByPublicId(appId)).thenReturn(Optional.of(row5));
    when(repo.rejectDocument(anyLong(), anyString(), anyString(), anyLong())).thenReturn(false);

    assertThatThrownBy(() -> service.reject(ACTOR, appId, "SALES_REG", "없어요"))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status().value()).isEqualTo(404));
    verify(repo, never()).updateApplicationStatus(anyLong(), any(), anyLong(), any());
    verify(audit, never()).append(any());
  }

  @Test
  void unknownApplicationIsNotFound() {
    when(repo.lockByPublicId(appId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.reject(ACTOR, appId, "SALES_REG", "사유"))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status().value()).isEqualTo(404));
  }

  @Test
  void invalidDocTypeOrReasonIsBadRequestBeforeAnyLock() {
    for (String[] bad :
        new String[][] {
          {"EKYC_L2", "사유"},
          {"business_reg", "사유"},
          {null, "사유"},
          {"SALES_REG", "  "},
          {"SALES_REG", null},
          {"SALES_REG", "x".repeat(501)}
        }) {
      assertThatThrownBy(() -> service.reject(ACTOR, appId, bad[0], bad[1]))
          .isInstanceOfSatisfying(
              ApiException.class, e -> assertThat(e.status().value()).isEqualTo(400));
    }
    verify(repo, never()).lockByPublicId(any());
    verify(audit, never()).append(any());
  }

  @Test
  void reasonAtTheLimitIsAccepted() {
    ApplicationRow row6 = row(1L, SellerApplicationStatus.VERIFYING);
    when(repo.lockByPublicId(appId)).thenReturn(Optional.of(row6));
    when(repo.rejectDocument(anyLong(), anyString(), anyString(), anyLong())).thenReturn(true);

    service.reject(ACTOR, appId, "SALES_REG", "x".repeat(500));

    verify(repo).rejectDocument(eq(APPLICANT), eq("SALES_REG"), eq("x".repeat(500)), eq(REVIEWER));
  }

  private ApplicationRow row(long id, SellerApplicationStatus status) {
    SellerFields fields = mock(SellerFields.class);
    when(fields.userId()).thenReturn(APPLICANT);
    ApplicationRow r = mock(ApplicationRow.class);
    when(r.id()).thenReturn(id);
    when(r.publicId()).thenReturn(appId);
    when(r.status()).thenReturn(status);
    when(r.fields()).thenReturn(fields);
    when(r.submittedAt()).thenReturn(Instant.EPOCH);
    return r;
  }
}
