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

import com.kovil.ai.api.AiFeature;
import com.kovil.ai.api.AiProvider;
import com.kovil.ai.api.AiProvider.ChatMessage;
import com.kovil.ai.api.AiProvider.Role;
import com.kovil.ai.api.AiProvider.TokenUsage;
import com.kovil.system.SettingsService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DefaultAiGatewayTest {

  /** 4,000 in and 4,000 out at Opus prices: ceil((4000*22000 + 4000*110000) / 1e6). */
  private static final long OPUS_RESERVATION_KRW = 528L;

  private static final String OPUS = "anthropic.claude-opus-5-5";
  private static final String HAIKU = "anthropic.claude-haiku-5-5";
  private static final long UNCAPPED = Long.MAX_VALUE;

  private AiProvider provider;
  private AiUsageRepository usage;
  private SettingsService settings;
  private AiProperties props;

  @BeforeEach
  void setUp() {
    provider = mock(AiProvider.class);
    usage = mock(AiUsageRepository.class);
    settings = mock(SettingsService.class);
    props = new AiProperties(true, null, null, null, false, null);
    when(provider.enabled()).thenReturn(true);
    when(settings.resolveBool("ai.enabled")).thenReturn(true);
    when(settings.resolveBool("ai.features.search.enabled")).thenReturn(true);
    when(settings.resolveBool("ai.hard_stop_on_budget")).thenReturn(true);
    when(settings.resolveLong("ai.monthly_budget_krw")).thenReturn(1_000L);
    when(settings.resolveLong("ai.features.search.budget_krw")).thenReturn(500L);
    when(settings.resolveLong("ai.budget_warn_pct")).thenReturn(80L);
    when(settings.resolveLong("ai.price.claude_opus.input_krw_per_mtok")).thenReturn(22_000L);
    when(settings.resolveLong("ai.price.claude_opus.output_krw_per_mtok")).thenReturn(110_000L);
    when(settings.resolveLong("ai.price.claude_haiku.input_krw_per_mtok")).thenReturn(1_100L);
    when(settings.resolveLong("ai.price.claude_haiku.output_krw_per_mtok")).thenReturn(5_500L);
    when(settings.resolveLong("ai.price.titan_embed.input_krw_per_mtok")).thenReturn(30L);
    when(settings.resolveText(anyString())).thenReturn("default");
    when(usage.tryReserve(any(LocalDate.class), any(), anyLong(), anyLong(), anyLong()))
        .thenReturn(true);
  }

  private void pinModel(String slug) {
    when(settings.resolveText("ai.features.search.model")).thenReturn(slug);
  }

  private DefaultAiGateway gateway() {
    return new DefaultAiGateway(provider, usage, props, settings);
  }

  private static List<ChatMessage> oneMessage(String text) {
    return List.of(new ChatMessage(Role.USER, text));
  }

  @Test
  void globalKillSwitchReturnsEmptyWithoutCalling() {
    when(settings.resolveBool("ai.enabled")).thenReturn(false);

    assertThat(gateway().embed(AiFeature.SEARCH, "hoodie")).isEmpty();
    assertThat(gateway().converse(AiFeature.SEARCH, "sys", oneMessage("q"))).isEmpty();
    verify(provider, never()).embed(anyString(), anyString());
    verify(provider, never()).converse(anyString(), anyString(), any());
  }

  @Test
  void disabledFeatureReturnsEmptyWithoutCalling() {
    when(settings.resolveBool("ai.features.search.enabled")).thenReturn(false);

    assertThat(gateway().embed(AiFeature.SEARCH, "hoodie")).isEmpty();
    verify(provider, never()).embed(anyString(), anyString());
  }

  @Test
  void unpricedModelFallsBackInsteadOfCalling() {
    when(settings.resolveBool("ai.features.support.enabled")).thenReturn(true);
    props = new AiProperties(true, null, null, "anthropic.some-unknown-model", false, null);

    assertThat(gateway().converse(AiFeature.SUPPORT, "sys", oneMessage("q"))).isEmpty();
    verify(provider, never()).converse(anyString(), anyString(), any());
  }

  @Test
  void environmentCapReachedFallsBackBeforeCalling() {
    when(usage.tryReserve(any(LocalDate.class), any(), anyLong(), eq(1_000L), eq(500L)))
        .thenReturn(false);

    assertThat(gateway().embed(AiFeature.SEARCH, "hoodie")).isEmpty();
    verify(provider, never()).embed(anyString(), anyString());
    verify(usage, never()).settle(any(LocalDate.class), any(), anyLong(), anyLong());
  }

  @Test
  void hardStopOffRemovesCapsButStillRecordsSpend() {
    when(settings.resolveBool("ai.hard_stop_on_budget")).thenReturn(false);
    when(provider.embed(anyString(), anyString()))
        .thenReturn(new AiProvider.Embedding(new float[] {0.1f}, TokenUsage.NONE));

    gateway().embed(AiFeature.SEARCH, "hoodie");

    verify(usage).tryReserve(any(LocalDate.class), any(), anyLong(), eq(UNCAPPED), eq(UNCAPPED));
  }

  @Test
  void reservesKrwAgainstBothCapsBeforeCalling() {
    when(provider.embed(anyString(), anyString()))
        .thenReturn(new AiProvider.Embedding(new float[] {0.1f}, TokenUsage.NONE));

    gateway().embed(AiFeature.SEARCH, "hoodie");

    // Embeddings bill input only: ceil(4000 * 30 / 1e6) = 1 KRW at Titan prices.
    verify(usage)
        .tryReserve(any(LocalDate.class), eq(AiFeature.SEARCH), eq(1L), eq(1_000L), eq(500L));
  }

  @Test
  void settlesToActualKrwAndRecordsIt() {
    when(provider.converse(eq(OPUS), anyString(), any()))
        .thenReturn(new AiProvider.Completion("ok", new TokenUsage(1_000_000, 0)));

    gateway().converse(AiFeature.SEARCH, "sys", oneMessage("q"));

    verify(usage)
        .settle(any(LocalDate.class), eq(AiFeature.SEARCH), eq(OPUS_RESERVATION_KRW), eq(22_000L));
    verify(usage)
        .record(any(LocalDate.class), eq(AiFeature.SEARCH), any(TokenUsage.class), eq(22_000L));
  }

  @Test
  void pinnedFeatureModelIsPassedToProvider() {
    pinModel("claude_haiku");
    when(provider.converse(anyString(), anyString(), any()))
        .thenReturn(new AiProvider.Completion("ok", TokenUsage.NONE));

    gateway().converse(AiFeature.SEARCH, "sys", oneMessage("q"));

    verify(provider).converse(eq(HAIKU), eq("sys"), any());
  }

  @Test
  void redactsBeforeProviderCall() {
    when(provider.embed(anyString(), anyString()))
        .thenReturn(new AiProvider.Embedding(new float[] {0.1f}, TokenUsage.NONE));

    gateway().embed(AiFeature.SEARCH, "call 010-1234-5678 for hoodie");

    ArgumentCaptor<String> sent = ArgumentCaptor.forClass(String.class);
    verify(provider).embed(eq(props.embeddingModel()), sent.capture());
    assertThat(sent.getValue()).isEqualTo("call [PHONE] for hoodie");
  }

  @Test
  void failedProviderCallSettlesHoldToZero() {
    when(provider.embed(anyString(), anyString())).thenThrow(new IllegalStateException("down"));

    assertThatThrownBy(() -> gateway().embed(AiFeature.SEARCH, "hoodie"))
        .isInstanceOf(IllegalStateException.class);
    verify(usage).settle(any(LocalDate.class), eq(AiFeature.SEARCH), anyLong(), eq(0L));
    verify(usage, never()).record(any(LocalDate.class), any(), any(TokenUsage.class), anyLong());
  }

  @Test
  void costRoundsUpPerCall() {
    var call = new DefaultAiGateway.Admitted(AiFeature.SEARCH, OPUS, 22_000, 110_000);

    assertThat(DefaultAiGateway.costKrw(call, new TokenUsage(1, 0))).isEqualTo(1L);
    assertThat(DefaultAiGateway.costKrw(call, new TokenUsage(1_000_000, 1_000_000)))
        .isEqualTo(132_000L);
    assertThat(DefaultAiGateway.costKrw(call, TokenUsage.NONE)).isZero();
  }

  @Test
  void promptHashIsStableSha256() {
    assertThat(DefaultAiGateway.sha256Hex("abc"))
        .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
  }
}
