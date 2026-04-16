package org.example.portfolioairag.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// 검색 단위의 문서 청크 모델이다.
// documentId로 원문 문서와 연결하고, chunkIndex로 원문 내 순서를 유지한다.
public record DocumentChunk(
    UUID id,
    UUID documentId,
    int chunkIndex,
    String content,
    List<Double> embedding,
    Instant createdAt
) {
}
