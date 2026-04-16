package org.example.portfolioairag.infrastructure.adapter.aicompat;

import java.util.List;
import org.example.portfolioairag.application.port.out.EmbeddingPort;
import org.example.portfolioairag.infrastructure.config.RagProviderProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@ConditionalOnExpression("'${app.rag.provider.mode:stub}' == 'live' and '${app.rag.ai.provider:gemini}' == 'openai'")
public class AiCompatibleEmbeddingAdapter implements EmbeddingPort {

  private final RestClient aiRestClient;
  private final RagProviderProperties properties;

  public AiCompatibleEmbeddingAdapter(RestClient aiRestClient, RagProviderProperties properties) {
    this.aiRestClient = aiRestClient;
    this.properties = properties;
  }

  @Override
  public List<Double> embed(String text) {
    EmbeddingsResponse response = aiRestClient.post()
        .uri("/embeddings")
        .body(new EmbeddingsRequest(
            properties.getAi().getEmbeddingModel(),
            text,
            properties.getAi().getEmbeddingDimensions()
        ))
        .retrieve()
        .body(EmbeddingsResponse.class);

    if (response == null || response.data() == null || response.data().isEmpty()) {
      throw new IllegalStateException("AI provider embeddings response did not contain embedding data");
    }

    return response.data().getFirst().embedding();
  }

  private record EmbeddingsRequest(
      String model,
      String input,
      Integer dimensions
  ) {
  }

  private record EmbeddingsResponse(
      List<EmbeddingItem> data
  ) {
  }

  private record EmbeddingItem(
      List<Double> embedding
  ) {
  }
}
