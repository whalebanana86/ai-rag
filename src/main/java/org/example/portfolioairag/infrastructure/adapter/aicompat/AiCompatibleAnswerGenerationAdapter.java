package org.example.portfolioairag.infrastructure.adapter.aicompat;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.example.portfolioairag.application.port.out.AnswerGenerationPort;
import org.example.portfolioairag.domain.model.RagAnswer;
import org.example.portfolioairag.domain.model.RetrievedContext;
import org.example.portfolioairag.infrastructure.config.RagProviderProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@ConditionalOnExpression("'${app.rag.provider.mode:stub}' == 'live' and '${app.rag.ai.provider:gemini}' == 'openai'")
public class AiCompatibleAnswerGenerationAdapter implements AnswerGenerationPort {

  private static final String INSTRUCTIONS = """
      You answer questions using only the provided retrieved context.
      If the context is insufficient, say that the answer could not be confirmed from the retrieved documents.
      Keep answers concise and factual.
      """;

  private final RestClient aiRestClient;
  private final RagProviderProperties properties;

  public AiCompatibleAnswerGenerationAdapter(RestClient aiRestClient, RagProviderProperties properties) {
    this.aiRestClient = aiRestClient;
    this.properties = properties;
  }

  @Override
  public RagAnswer generate(String question, List<RetrievedContext> contexts) {
    if (contexts.isEmpty()) {
      return new RagAnswer(
          "관련 문서를 찾지 못했습니다. 문서를 먼저 등록한 뒤 다시 질문해 주세요.",
          List.of()
      );
    }

    String serializedContext = contexts.stream()
        .map(context -> "[%s] %s%n%s".formatted(context.title(), context.source(), context.snippet()))
        .collect(Collectors.joining("\n\n"));

    ResponsesResponse response = aiRestClient.post()
        .uri("/responses")
        .body(new OpenAiResponsesRequest(
            properties.getAi().getResponseModel(),
            INSTRUCTIONS,
            "Question:\n%s\n\nRetrieved context:\n%s".formatted(question, serializedContext)
        ))
        .retrieve()
        .body(ResponsesResponse.class);

    String answer = extractOutputText(response);
    return new RagAnswer(answer, contexts);
  }

  private String extractOutputText(ResponsesResponse response) {
    if (response == null || response.output() == null) {
      throw new IllegalStateException("AI provider responses API returned an empty body");
    }

    return response.output().stream()
        .filter(item -> "message".equals(item.type()))
        .filter(item -> item.content() != null)
        .flatMap(item -> item.content().stream())
        .filter(content -> "output_text".equals(content.type()))
        .map(ResponseContent::text)
        .filter(Objects::nonNull)
        .collect(Collectors.joining())
        .strip();
  }

  private record OpenAiResponsesRequest(
      String model,
      String instructions,
      String input
  ) {
  }

  private record ResponsesResponse(
      List<ResponseItem> output
  ) {
  }

  private record ResponseItem(
      String type,
      List<ResponseContent> content
  ) {
  }

  private record ResponseContent(
      String type,
      String text
  ) {
  }
}
