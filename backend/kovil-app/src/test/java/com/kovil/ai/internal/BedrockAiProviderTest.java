package com.kovil.ai.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.ai.api.AiProvider.ChatMessage;
import com.kovil.ai.api.AiProvider.Completion;
import com.kovil.ai.api.AiProvider.Embedding;
import com.kovil.ai.api.AiProvider.Role;
import java.util.List;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ConversationRole;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseOutput;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseRequest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelRequest;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelResponse;
import software.amazon.awssdk.services.bedrockruntime.model.Message;
import software.amazon.awssdk.services.bedrockruntime.model.TokenUsage;
import tools.jackson.databind.json.JsonMapper;

class BedrockAiProviderTest {

  private final BedrockRuntimeClient client = mock(BedrockRuntimeClient.class);
  private final AiProperties props =
      new AiProperties(true, "ap-northeast-2", null, null, false, null);
  private final BedrockAiProvider provider =
      new BedrockAiProvider(client, JsonMapper.builder().build());

  @Test
  void embedParsesVectorAndInputTokens() {
    when(client.invokeModel(any(InvokeModelRequest.class)))
        .thenReturn(
            InvokeModelResponse.builder()
                .body(
                    SdkBytes.fromUtf8String(
                        "{\"embedding\":[0.5,-0.25,1.0],\"inputTextTokenCount\":4}"))
                .build());

    Embedding e = provider.embed("amazon.titan-embed-text-v2:0", "hoodie");

    assertThat(e.vector()).containsExactly(0.5f, -0.25f, 1.0f);
    assertThat(e.usage().inputTokens()).isEqualTo(4);
    verify(client).invokeModel(any(InvokeModelRequest.class));
  }

  @Test
  void converseUsesConfiguredModelAndReadsTextAndUsage() {
    when(client.converse(any(ConverseRequest.class)))
        .thenReturn(
            ConverseResponse.builder()
                .output(
                    ConverseOutput.fromMessage(
                        Message.builder()
                            .role(ConversationRole.ASSISTANT)
                            .content(ContentBlock.fromText(" 답변 "))
                            .build()))
                .usage(TokenUsage.builder().inputTokens(12).outputTokens(3).build())
                .build());

    Completion c =
        provider.converse(
            "anthropic.claude-opus-5-5", "sys", List.of(new ChatMessage(Role.USER, "q")));

    assertThat(c.text()).isEqualTo("답변");
    assertThat(c.usage().inputTokens()).isEqualTo(12);
    assertThat(c.usage().outputTokens()).isEqualTo(3);
  }
}
