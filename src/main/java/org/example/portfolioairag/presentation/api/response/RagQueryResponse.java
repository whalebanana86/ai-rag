package org.example.portfolioairag.presentation.api.response;

import java.util.List;
import java.util.UUID;
import org.example.portfolioairag.domain.model.RagAnswer;
import org.example.portfolioairag.domain.model.RetrievedContext;

// API 응답에서 domain 모델을 직접 노출하지 않기 위한 변환 DTO다.
// answer와 근거 contexts를 같이 내려줘서 RAG 응답의 출처를 확인할 수 있게 한다.
public record RagQueryResponse(
    String answer,
    List<ContextItem> contexts
) {
  public static RagQueryResponse from(RagAnswer answer) {
    return new RagQueryResponse(
        answer.answer(),
        answer.contexts().stream().map(ContextItem::from).toList()
    );
  }

  public record ContextItem(
      UUID documentId,
      String title,
      String source,
      String snippet,
      double score
  ) {
    // score를 같이 노출하는 이유는 이후 threshold/debugging/UX 개선에 활용하기 위해서다.
    public static ContextItem from(RetrievedContext context) {
      return new ContextItem(
          context.documentId(),
          context.title(),
          context.source(),
          context.snippet(),
          context.score()
      );
    }
  }
}
