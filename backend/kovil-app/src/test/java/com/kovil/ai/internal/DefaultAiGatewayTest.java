package com.kovil.ai.internal;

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

import com.kovil.ai.api.AiBudgetExceededException;
import com.kovil.ai.api.AiFeature;
import com.kovil.ai.api.AiProvider;
import com.kovil.ai.api.AiProvider.ChatMessage;
import com.kovil.ai.api.AiProvider.Role;
import com.kovil.ai.api.AiProvider.TokenUsage;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DefaultAiGatewayTest {

  private static final long RESERVED = DefaultAiGateway.RESERVATION_TOKENS;

  private AiProvider provider;
  private AiUsageRepository usage;

  @BeforeEach
  void setUp() {
    provider = mock(AiProvider.class);
    usage = mock(AiUsageRepository.class);
    when(provider.enabled()).thenReturn(true);
  }

  private DefaultAiGateway gateway(long budget) {
    AiProperties props = new AiProperties(true, null, null, null, false, null, budget);
    return new DefaultAiGateway(provider, usage, props);
  }

  @Test
  void disabledProviderReturnsEmptyWithoutCalling() {
    when(provider.enabled()).thenReturn(false);

    assertThat(gateway(100).embed(AiFeature.SEARCH, "hoodie")).isEmpty();
    assertThat(gateway(100).converse(AiFeature.SUPPORT, "sys", List.of())).isEmpty();
    verify(provider, never()).embed(anyString());
  }

  @Test
  void overBudgetFailsClosedBeforeAnyCall() {
    when(usage.tryReserve(any(LocalDate.class), anyLong(), anyLong())).thenReturn(false);
    when(usage.tokensSince(any(LocalDate.class))).thenReturn(500L);

    assertThatThrownBy(() -> gateway(500).embed(AiFeature.CATEGORIZATION, "tee"))
        .isInstanceOf(AiBudgetExceededException.class)
        .hasMessageContaining("CATEGORIZATION");
    verify(provider, never()).embed(anyString());
  }

  @Test
  void zeroBudgetBlocksEverything() {
    when(usage.tryReserve(any(LocalDate.class), anyLong(), anyLong())).thenReturn(false);

    assertThatThrownBy(() -> gateway(0).embed(AiFeature.SEARCH, "tee"))
        .isInstanceOf(AiBudgetExceededException.class);
    verify(provider, never()).embed(anyString());
  }

  @Test
  void reservesAgainstTheCapBeforeCalling() {
    when(usage.tryReserve(any(LocalDate.class), anyLong(), anyLong())).thenReturn(true);
    when(provider.embed(anyString()))
        .thenReturn(new AiProvider.Embedding(new float[] {0.1f}, TokenUsage.NONE));

    gateway(1000).embed(AiFeature.SEARCH, "hoodie");

    verify(usage).tryReserve(any(LocalDate.class), eq(RESERVED), eq(1000L));
  }

  @Test
  void redactsBeforeProviderAndSettlesActualUsage() {
    when(usage.tryReserve(any(LocalDate.class), anyLong(), anyLong())).thenReturn(true);
    when(provider.embed(anyString()))
        .thenReturn(new AiProvider.Embedding(new float[] {0.1f}, new TokenUsage(7, 0)));

    gateway(1000).embed(AiFeature.SEARCH, "call 010-1234-5678 for hoodie");

    ArgumentCaptor<String> sent = ArgumentCaptor.forClass(String.class);
    verify(provider).embed(sent.capture());
    assertThat(sent.getValue()).isEqualTo("call [PHONE] for hoodie");
    verify(usage).record(any(LocalDate.class), any(AiFeature.class), any(TokenUsage.class));
    verify(usage).settle(any(LocalDate.class), eq(RESERVED), eq(7L));
  }

  @Test
  void failedProviderCallSettlesReservationToZero() {
    when(usage.tryReserve(any(LocalDate.class), anyLong(), anyLong())).thenReturn(true);
    when(provider.embed(anyString())).thenThrow(new IllegalStateException("upstream down"));

    assertThatThrownBy(() -> gateway(1000).embed(AiFeature.SEARCH, "hoodie"))
        .isInstanceOf(IllegalStateException.class);
    verify(usage).settle(any(LocalDate.class), eq(RESERVED), eq(0L));
    verify(usage, never())
        .record(any(LocalDate.class), any(AiFeature.class), any(TokenUsage.class));
  }

  @Test
  void converseRedactsEveryMessage() {
    when(usage.tryReserve(any(LocalDate.class), anyLong(), anyLong())).thenReturn(true);
    when(provider.converse(anyString(), any()))
        .thenReturn(new AiProvider.Completion("ok", new TokenUsage(1, 1)));

    gateway(1000)
        .converse(
            AiFeature.SUPPORT, "sys", List.of(new ChatMessage(Role.USER, "mail kim@example.com")));

    verify(provider).converse(anyString(), eq(List.of(new ChatMessage(Role.USER, "mail [EMAIL]"))));
    verify(usage).settle(any(LocalDate.class), eq(RESERVED), eq(2L));
  }

  @Test
  void promptHashIsStableSha256() {
    assertThat(DefaultAiGateway.sha256Hex("abc"))
        .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
  }
}
