package com.kovil.community.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.community.api.CommunityDtos;
import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaPurpose;
import com.kovil.media.api.MediaView;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.ApiException;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationInputException;
import com.kovil.translation.api.TranslationResult;
import com.kovil.translation.api.TranslationResult.Outcome;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class CommunityServiceRulesTest {

  private final TranslationApi translation = mock(TranslationApi.class);
  private final CommunityRepository repo = mock(CommunityRepository.class);
  private final MediaApi media = mock(MediaApi.class);
  private final CommunityService service =
      new CommunityService(
          repo,
          mock(CommunityModerationRepository.class),
          mock(RateLimiter.class),
          translation,
          mock(ApplicationEventPublisher.class),
          media);

  @Test
  void memberUnderPostingSanctionCannotPostOrComment() {
    CommunityModerationRepository moderation = mock(CommunityModerationRepository.class);
    when(moderation.postingBlocked(7L)).thenReturn(true);
    CommunityService restricted =
        new CommunityService(
            repo,
            moderation,
            mock(RateLimiter.class),
            translation,
            mock(ApplicationEventPublisher.class),
            media);

    assertThatThrownBy(() -> restricted.createPost(7L, null)).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> restricted.addComment(7L, UUID.randomUUID(), null))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insertPost(anyLong(), any(), any(), any(), any(), any(), any());
  }

  @Test
  void sameOrUnknownLanguageIsShownAsWritten() {
    assertThat(service.render("hello", "en", "en"))
        .isEqualTo(new CommunityService.Rendered("hello", null));
    assertThat(service.render("hello", null, "ko"))
        .isEqualTo(new CommunityService.Rendered("hello", null));
    assertThat(service.render("hello", "en", null))
        .isEqualTo(new CommunityService.Rendered("hello", null));
  }

  @Test
  void otherLanguageIsTranslatedIntoViewerLanguageWithSourceLabel() {
    when(translation.translate("안녕", "en"))
        .thenReturn(new TranslationResult("hi", Outcome.TRANSLATED));

    assertThat(service.render("안녕", "ko", "en"))
        .isEqualTo(new CommunityService.Rendered("hi", "ko"));
  }

  @Test
  void unsupportedViewerLanguageReadsEnglish() {
    when(translation.translate("hola", "en"))
        .thenReturn(new TranslationResult("hello", Outcome.CACHED));

    assertThat(service.render("hola", "es", "ja"))
        .isEqualTo(new CommunityService.Rendered("hello", "es"));
  }

  @Test
  void failedTranslationFallsBackToOriginalWithoutLabel() {
    when(translation.translate("hola", "en"))
        .thenReturn(new TranslationResult("hola", Outcome.FALLBACK_ORIGINAL));

    assertThat(service.render("hola", "es", "en"))
        .isEqualTo(new CommunityService.Rendered("hola", null));
  }

  @Test
  void rejectedTranslationInputFallsBackToOriginal() {
    when(translation.translate(any(), any())).thenThrow(new TranslationInputException("bad"));

    assertThat(service.render("hola", "es", "en"))
        .isEqualTo(new CommunityService.Rendered("hola", null));
  }

  @Test
  void unknownQuestionTopicIsRejected() {
    assertThatThrownBy(
            () ->
                service.createPost(
                    1L,
                    new CommunityDtos.NewPost(
                        "QUESTION", "BOGUS", "Which size?", null, List.of(), "en")))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void reportReasonMustBeAFixedCode() {
    UUID post = UUID.randomUUID();
    when(repo.postRef(post)).thenReturn(Optional.of(new CommunityRows.PostRef(1L, 2L, "VISIBLE")));

    assertThatThrownBy(() -> service.report(3L, post, "free text reason"))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insertReport(anyLong(), anyLong(), any());
  }

  @Test
  void localeKeepsOnlyTwoLowercaseLetters() {
    assertThat(CommunityService.localeOf("ko")).isEqualTo("ko");
    assertThat(CommunityService.localeOf("KO")).isNull();
    assertThat(CommunityService.localeOf("zh-Hans")).isNull();
    assertThat(CommunityService.localeOf(" ")).isNull();
  }

  @Test
  void ootdPhotoMustBeAReadyOwnedCommunityUpload() {
    UUID photo = UUID.randomUUID();

    service.createPost(
        7L,
        new CommunityDtos.NewPost("OOTD", null, "Seoul coat", photo.toString(), List.of(), "en"));

    verify(media).requireReadyOwned(7L, MediaPurpose.COMMUNITY, List.of(photo));
    verify(repo)
        .insertPost(
            eq(7L), eq("OOTD"), eq(null), eq("en"), eq("Seoul coat"), eq(photo.toString()), any());
  }

  @Test
  void photoKeyThatIsNotAMediaIdIsRejected() {
    assertThatThrownBy(
            () ->
                service.createPost(
                    7L,
                    new CommunityDtos.NewPost(
                        "OOTD", null, "Seoul coat", "https://evil.example/x.jpg", List.of(), "en")))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insertPost(anyLong(), any(), any(), any(), any(), any(), any());
  }

  @Test
  void ootdWithoutPhotoIsRejected() {
    assertThatThrownBy(
            () ->
                service.createPost(
                    7L,
                    new CommunityDtos.NewPost("OOTD", null, "Seoul coat", " ", List.of(), "en")))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void postPhotoIsReturnedAsCdnUrlAndLegacyKeyIsDropped() {
    UUID photo = UUID.randomUUID();
    UUID post = UUID.randomUUID();
    when(repo.findPost(3L, post))
        .thenReturn(Optional.of(row(post, photo.toString())))
        .thenReturn(Optional.of(row(post, "https://legacy.example/x.jpg")));
    when(media.publicViews(List.of(photo)))
        .thenReturn(
            List.of(new MediaView(photo, MediaPurpose.COMMUNITY, "t", "https://cdn/m.jpg", "l")));

    assertThat(service.findPost(3L, post, null).photoKey()).isEqualTo("https://cdn/m.jpg");
    assertThat(service.findPost(3L, post, null).photoKey()).isNull();
  }

  private static CommunityRows.PostRow row(UUID publicId, String photoKey) {
    return new CommunityRows.PostRow(
        1L,
        publicId,
        2L,
        "OOTD",
        null,
        null,
        "Mia",
        "Seoul coat",
        photoKey,
        0L,
        0L,
        false,
        false,
        Instant.parse("2026-12-01T00:00:00Z"));
  }
}
