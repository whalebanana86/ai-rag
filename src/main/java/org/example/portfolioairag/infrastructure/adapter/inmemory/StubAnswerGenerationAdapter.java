package org.example.portfolioairag.infrastructure.adapter.inmemory;

import java.util.List;
import java.util.stream.Collectors;
import org.example.portfolioairag.application.port.out.AnswerGenerationPort;
import org.example.portfolioairag.domain.model.RagAnswer;
import org.example.portfolioairag.domain.model.RetrievedContext;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.rag.provider.mode", havingValue = "stub", matchIfMissing = true)
// live AI 호출 없이도 근거 기반 응답 형태를 흉내 내는 스텁이다.
// 개발 중에는 응답 품질보다 흐름과 API 계약을 유지하는 것이 목적이다.
public class StubAnswerGenerationAdapter implements AnswerGenerationPort {

  @Override
  public RagAnswer generate(String question, List<RetrievedContext> contexts) {
    if (contexts.isEmpty()) {
      return new RagAnswer(
          "관련 문서를 찾지 못했습니다. 문서를 먼저 등록한 뒤 다시 질문해 주세요.",
          List.of()
      );
    }

    String contextSummary = contexts.stream()
        .map(context -> context.title() + ": " + context.snippet())
        .collect(Collectors.joining(" / "));

    String answer = "질문: " + question + " | 근거 문서 기반 요약: " + contextSummary;
    return new RagAnswer(answer, contexts);
  }
}
