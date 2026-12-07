package com.kovil.ai.internal;

import com.kovil.ai.api.AiProvider;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ConversationRole;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseRequest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.InferenceConfiguration;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelRequest;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelResponse;
import software.amazon.awssdk.services.bedrockruntime.model.Message;
import software.amazon.awssdk.services.bedrockruntime.model.SystemContentBlock;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Bedrock adapter: Titan Text Embeddings v2 for vectors, Converse for chat (ADR-037). */
final class BedrockAiProvider implements AiProvider {

  static final int EMBEDDING_DIM = 1024;
  static final int MAX_OUTPUT_TOKENS = 512;

  private final BedrockRuntimeClient client;
  private final AiProperties props;
  private final JsonMapper json;

  BedrockAiProvider(BedrockRuntimeClient client, AiProperties props, JsonMapper json) {
    this.client = client;
    this.props = props;
    this.json = json;
  }

  @Override
  public boolean enabled() {
    return true;
  }

  @Override
  public Embedding embed(String text) {
    String body =
        json.writeValueAsString(
            Map.of("inputText", text, "dimensions", EMBEDDING_DIM, "normalize", true));
    InvokeModelResponse response =
        client.invokeModel(
            InvokeModelRequest.builder()
                .modelId(props.embeddingModel())
                .contentType("application/json")
                .accept("application/json")
                .body(SdkBytes.fromUtf8String(body))
                .build());
    JsonNode node = json.readTree(response.body().asUtf8String());
    return new Embedding(
        toVector(node.path("embedding")),
        new TokenUsage(node.path("inputTextTokenCount").asInt(0), 0));
  }

  @Override
  public Completion converse(String system, List<ChatMessage> messages) {
    ConverseRequest request =
        ConverseRequest.builder()
            .modelId(props.effectiveChatModel())
            .system(SystemContentBlock.builder().text(system).build())
            .messages(messages.stream().map(BedrockAiProvider::toMessage).toList())
            .inferenceConfig(
                InferenceConfiguration.builder()
                    .maxTokens(MAX_OUTPUT_TOKENS)
                    .temperature(0.0f)
                    .build())
            .build();
    ConverseResponse response = client.converse(request);
    String text =
        response.output().message().content().stream()
            .map(ContentBlock::text)
            .filter(t -> t != null)
            .reduce("", String::concat)
            .strip();
    int in = response.usage() == null ? 0 : response.usage().inputTokens();
    int out = response.usage() == null ? 0 : response.usage().outputTokens();
    return new Completion(text, new TokenUsage(in, out));
  }

  private static Message toMessage(ChatMessage m) {
    ConversationRole role =
        m.role() == Role.ASSISTANT ? ConversationRole.ASSISTANT : ConversationRole.USER;
    return Message.builder().role(role).content(ContentBlock.fromText(m.text())).build();
  }

  private static float[] toVector(JsonNode array) {
    float[] vector = new float[array.size()];
    for (int i = 0; i < vector.length; i++) {
      vector[i] = (float) array.get(i).asDouble();
    }
    return vector;
  }
}
