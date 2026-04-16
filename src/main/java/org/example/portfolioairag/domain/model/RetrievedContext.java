package org.example.portfolioairag.domain.model;

import java.util.UUID;

// 검색 결과에서 실제 답변 생성에 넘길 최소 근거 정보다.
// 문서 식별자, 출처, snippet, score만 있으면 응답과 디버깅에 충분하다.
public record RetrievedContext(
    UUID documentId,
    String title,
    String source,
    String snippet,
    double score
) {
}
