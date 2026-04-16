package org.example.portfolioairag.infrastructure.adapter.gemini;

import java.util.List;
import org.example.portfolioairag.application.port.out.EmbeddingPort;
import org.example.portfolioairag.infrastructure.config.RagProviderProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@ConditionalOnExpression("'${app.rag.provider.mode:stub}' == 'live' and '${app.rag.ai.provider:gemini}' == 'gemini'")
// Gemini의 embedContent를 감싸는 전용 어댑터다.
// OpenAI 계열과 API 형식이 달라서 provider별 구현을 분리했다.
public class GeminiEmbeddingAdapter implements EmbeddingPort {

  private final RestClient aiRestClient;
  private final RagProviderProperties properties;

  public GeminiEmbeddingAdapter(RestClient aiRestClient, RagProviderProperties properties) {
    this.aiRestClient = aiRestClient;
    this.properties = properties;
  }

  @Override
  public List<Double> embed(String text) {
    String model = properties.getAi().getEmbeddingModel();
    EmbedContentResponse response = aiRestClient.post()
        .uri("/models/{model}:embedContent", model)
        .body(new EmbedContentRequest(
            "models/" + model,
            new Content(List.of(new Part(text))),
            properties.getAi().getEmbeddingDimensions()
        ))
        .retrieve()
        .body(EmbedContentResponse.class);

    if (response == null || response.embedding() == null || response.embedding().values() == null) {
      throw new IllegalStateException("Gemini embedContent response did not contain embedding values");
    }

    // 코사인 유사도 검색을 안정적으로 쓰기 위해 저장 전 정규화한다.
    return normalize(response.embedding().values());
  }

  private List<Double> normalize(List<Double> values) {
    double magnitudeSquared = values.stream()
        .mapToDouble(value -> value * value)
        .sum();

    if (magnitudeSquared == 0.0d) {
      return values;
    }

    double magnitude = Math.sqrt(magnitudeSquared);
    return values.stream()
        .map(value -> value / magnitude)
        .toList();
  }

  private record EmbedContentRequest(
      String model,
      Content content,
      Integer outputDimensionality
  ) {
  }

  private record Content(
      List<Part> parts
  ) {
  }

  private record Part(
      String text
  ) {
  }

  private record EmbedContentResponse(
      Embedding embedding
  ) {
  }

  private record Embedding(
      List<Double> values
  ) {
  }
}
