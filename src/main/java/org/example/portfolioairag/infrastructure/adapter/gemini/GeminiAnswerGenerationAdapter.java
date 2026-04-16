package org.example.portfolioairag.infrastructure.adapter.gemini;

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
@ConditionalOnExpression("'${app.rag.provider.mode:stub}' == 'live' and '${app.rag.ai.provider:gemini}' == 'gemini'")
// Gemini generateContent 기반 답변 생성 어댑터다.
// 검색 결과만 근거로 쓰게 해서 "모델 자유 생성"보다 RAG 답변에 가깝게 제한한다.
public class GeminiAnswerGenerationAdapter implements AnswerGenerationPort {

  private static final String SYSTEM_INSTRUCTION = """
      You answer questions using only the provided retrieved context.
      If the context is insufficient, say that the answer could not be confirmed from the retrieved documents.
      Keep answers concise and factual.
      """;

  private final RestClient aiRestClient;
  private final RagProviderProperties properties;

  public GeminiAnswerGenerationAdapter(RestClient aiRestClient, RagProviderProperties properties) {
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
    // systemInstruction과 user prompt를 분리해 두는 이유는
    // 근거 기반 답변 규칙과 실제 질문/컨텍스트를 구분하기 위해서다.
    String prompt = "Question:\n%s\n\nRetrieved context:\n%s".formatted(question, serializedContext);

    String model = properties.getAi().getResponseModel();
    GenerateContentResponse response = aiRestClient.post()
        .uri("/models/{model}:generateContent", model)
        .body(new GenerateContentRequest(
            new Content(List.of(new Part(SYSTEM_INSTRUCTION))),
            List.of(new UserContent("user", List.of(new Part(prompt))))
        ))
        .retrieve()
        .body(GenerateContentResponse.class);

    return new RagAnswer(extractText(response), contexts);
  }

  private String extractText(GenerateContentResponse response) {
    if (response == null || response.candidates() == null) {
      throw new IllegalStateException("Gemini generateContent response did not contain candidates");
    }

    return response.candidates().stream()
        .map(Candidate::content)
        .filter(Objects::nonNull)
        .filter(content -> content.parts() != null)
        .flatMap(content -> content.parts().stream())
        .map(Part::text)
        .filter(Objects::nonNull)
        .collect(Collectors.joining())
        .strip();
  }

  private record GenerateContentRequest(
      Content systemInstruction,
      List<UserContent> contents
  ) {
  }

  private record Content(
      List<Part> parts
  ) {
  }

  private record UserContent(
      String role,
      List<Part> parts
  ) {
  }

  private record Part(
      String text
  ) {
  }

  private record GenerateContentResponse(
      List<Candidate> candidates
  ) {
  }

  private record Candidate(
      Content content
  ) {
  }
}
