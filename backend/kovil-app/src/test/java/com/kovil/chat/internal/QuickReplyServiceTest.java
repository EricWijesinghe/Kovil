package com.kovil.chat.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.chat.api.QuickReplyDtos.CreateQuickReplyRequest;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class QuickReplyServiceTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-09T00:00:00Z"), ZoneOffset.UTC);

  private final QuickReplyRepository repo = mock(QuickReplyRepository.class);
  private final QuickReplyService service = new QuickReplyService(repo, CLOCK);

  @Test
  void trimsAndSavesOwnReply() {
    var view = service.add(7L, new CreateQuickReplyRequest("  We will ship today.  "));

    assertThat(view.body()).isEqualTo("We will ship today.");
    verify(repo)
        .insert(
            any(UUID.class),
            eq(7L),
            eq("We will ship today."),
            eq(Instant.parse("2026-12-09T00:00:00Z")));
  }

  @Test
  void rejectsBlankReplyBeforeTouchingStorage() {
    assertThatThrownBy(() -> service.add(7L, new CreateQuickReplyRequest("   ")))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insert(any(), anyLong(), any(), any());
  }

  @Test
  void refusesWhenSellerIsAtTheCap() {
    when(repo.count(7L)).thenReturn((long) QuickReplyService.MAX_REPLIES);

    assertThatThrownBy(() -> service.add(7L, new CreateQuickReplyRequest("hi")))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> assertThat(e.code()).isEqualTo(QuickReplyService.LIMIT_REACHED));
    verify(repo, never()).insert(any(), anyLong(), any(), any());
  }

  @Test
  void deleteOfAnotherSellersReplyIsNotFound() {
    UUID id = UUID.randomUUID();
    when(repo.delete(8L, id)).thenReturn(0);

    assertThatThrownBy(() -> service.delete(8L, id)).isInstanceOf(ApiException.class);
  }
}
