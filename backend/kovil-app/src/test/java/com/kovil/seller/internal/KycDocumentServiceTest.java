package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaApi.ReviewUrl;
import com.kovil.media.api.MediaPurpose;
import com.kovil.seller.api.SellerDtos.KycDocumentLink;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.shared.web.ApiException;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.annotation.Transactional;

class KycDocumentServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-10T03:00:00Z");
  private static final Actor STAFF = new Actor(42L, Set.of(Role.STAFF));
  private static final UUID SELLER_PUBLIC_ID =
      UUID.fromString("0196a000-0000-7000-8000-00000000aa01");
  private static final UUID MEDIA_ID = UUID.fromString("0196a000-0000-7000-8000-00000000bb01");

  private SellerRepository repo;
  private MediaApi media;
  private AuditWriter audit;
  private StepUpVerifier stepUp;
  private KycDocumentService service;

  @BeforeEach
  void setUp() {
    repo = mock(SellerRepository.class);
    media = mock(MediaApi.class);
    audit = mock(AuditWriter.class);
    stepUp = mock(StepUpVerifier.class);
    service = new KycDocumentService(repo, media, audit, stepUp);
    when(stepUp.consume(any(), anyString())).thenReturn(true);
    when(repo.findProfileByPublicId(SELLER_PUBLIC_ID)).thenReturn(Optional.of(profile()));
    when(repo.kycDocumentMediaId(7L, "BUSINESS_REG")).thenReturn(Optional.of(MEDIA_ID));
  }

  @Test
  void withoutStepUpNothingIsIssuedOrAudited() {
    when(stepUp.consume(any(), any())).thenReturn(false);

    assertThatThrownBy(() -> service.viewForSeller(STAFF, SELLER_PUBLIC_ID, "BUSINESS_REG", null))
        .isInstanceOf(ProblemException.class);
    verifyNoInteractions(media);
    verifyNoInteractions(audit);
  }

  @Test
  void viewReturnsShortLivedLinkAndWritesAuditRow() {
    when(media.signedReviewUrl(7L, MediaPurpose.SELLER_DOC, MEDIA_ID))
        .thenReturn(
            Optional.of(
                new ReviewUrl(
                    "https://s3.example/doc", NOW.plus(Duration.ofMinutes(5)), "APPROVED")));

    KycDocumentLink link = service.viewForSeller(STAFF, SELLER_PUBLIC_ID, "BUSINESS_REG", "token");

    assertThat(link.docType()).isEqualTo("BUSINESS_REG");
    assertThat(link.url()).isEqualTo("https://s3.example/doc");
    ArgumentCaptor<AuditEvent> event = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(event.capture());
    assertThat(event.getValue().action()).isEqualTo(KycDocumentService.ACTION);
    assertThat(event.getValue().targetType()).isEqualTo("seller");
    assertThat(event.getValue().targetId()).isEqualTo(SELLER_PUBLIC_ID.toString());
    assertThat(event.getValue().actorId()).isEqualTo(42L);
    assertThat(event.getValue().after())
        .contains(
            "\"docType\":\"BUSINESS_REG\"",
            "\"moderation\":\"APPROVED\"",
            "\"mediaId\":\"" + MEDIA_ID + "\"");
  }

  @Test
  void auditFailureReturnsNoLink() {
    when(media.signedReviewUrl(7L, MediaPurpose.SELLER_DOC, MEDIA_ID))
        .thenReturn(
            Optional.of(
                new ReviewUrl(
                    "https://s3.example/doc", NOW.plus(Duration.ofMinutes(5)), "APPROVED")));
    doThrow(new IllegalStateException("audit chain unavailable")).when(audit).append(any());

    assertThatThrownBy(
            () -> service.viewForSeller(STAFF, SELLER_PUBLIC_ID, "BUSINESS_REG", "token"))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void linkExpiresWithinFiveMinutesOfTheMediaLayer() {
    when(media.signedReviewUrl(7L, MediaPurpose.SELLER_DOC, MEDIA_ID))
        .thenReturn(
            Optional.of(
                new ReviewUrl(
                    "https://s3.example/doc", NOW.plus(MediaApi.REVIEW_URL_TTL), "APPROVED")));

    KycDocumentLink link = service.viewForSeller(STAFF, SELLER_PUBLIC_ID, "BUSINESS_REG", "token");

    assertThat(Duration.between(NOW, link.expiresAt())).isLessThanOrEqualTo(Duration.ofMinutes(5));
  }

  @Test
  void unknownDocTypeIsNotFoundAndTheMissIsAudited() {
    assertThatThrownBy(() -> service.viewForSeller(STAFF, SELLER_PUBLIC_ID, "PASS\"PORT", "token"))
        .isInstanceOf(ApiException.class);
    verifyNoInteractions(media);
    AuditEvent event = deniedEvent();
    assertThat(event.targetId()).isEqualTo(SELLER_PUBLIC_ID.toString());
    // Raw input never reaches the audit JSON.
    assertThat(event.after()).contains("\"docType\":\"UNKNOWN\"").doesNotContain("PASS");
  }

  @Test
  void documentWithoutReadyFileIsNotFoundAndTheMissIsAudited() {
    when(media.signedReviewUrl(eq(7L), eq(MediaPurpose.SELLER_DOC), any()))
        .thenReturn(Optional.empty());

    assertThatThrownBy(
            () -> service.viewForSeller(STAFF, SELLER_PUBLIC_ID, "BUSINESS_REG", "token"))
        .isInstanceOf(ApiException.class);
    assertThat(deniedEvent().after()).contains("\"docType\":\"BUSINESS_REG\"");
  }

  @Test
  void unknownSellerIsNotFoundAndTheMissIsAudited() {
    UUID unknown = UUID.fromString("0196a000-0000-7000-8000-00000000dd01");
    when(repo.findProfileByPublicId(unknown)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.viewForSeller(STAFF, unknown, "BUSINESS_REG", "token"))
        .isInstanceOf(ApiException.class);
    assertThat(deniedEvent().targetId()).isEqualTo(unknown.toString());
  }

  /**
   * A not-found answer must not roll back the step-up consume, or one MFA token could probe ids and
   * document types without limit.
   */
  @Test
  void notFoundKeepsTheStepUpTokenSpent() throws NoSuchMethodException {
    for (String name : new String[] {"viewForSeller", "viewForApplication"}) {
      Transactional tx =
          KycDocumentService.class
              .getMethod(name, Actor.class, UUID.class, String.class, String.class)
              .getAnnotation(Transactional.class);
      assertThat(tx.noRollbackFor()).contains(ApiException.class);
    }
  }

  private AuditEvent deniedEvent() {
    ArgumentCaptor<AuditEvent> event = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(event.capture());
    assertThat(event.getValue().action()).isEqualTo(KycDocumentService.ACTION_DENIED);
    assertThat(event.getValue().after()).doesNotContain("url");
    return event.getValue();
  }

  @Test
  void applicationViewIsAuditedAgainstTheApplication() {
    UUID application = UUID.fromString("0196a000-0000-7000-8000-00000000cc01");
    when(repo.applicationUserId(application)).thenReturn(Optional.of(7L));
    when(media.signedReviewUrl(7L, MediaPurpose.SELLER_DOC, MEDIA_ID))
        .thenReturn(
            Optional.of(
                new ReviewUrl(
                    "https://s3.example/doc", NOW.plus(Duration.ofMinutes(5)), "APPROVED")));

    service.viewForApplication(STAFF, application, "BUSINESS_REG", "token");

    ArgumentCaptor<AuditEvent> event = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(event.capture());
    assertThat(event.getValue().targetType()).isEqualTo("seller_application");
    assertThat(event.getValue().targetId()).isEqualTo(application.toString());
  }

  private static ProfileRow profile() {
    return new ProfileRow(
        7L, SELLER_PUBLIC_ID, "Shop", "SOLE", null, null, "L2_APPROVED", "L2", "OK", NOW, null);
  }
}
