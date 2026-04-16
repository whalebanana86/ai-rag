package org.example.portfolioairag.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// 관리 단위의 원문 문서 모델이다.
// 검색은 청크 단위로 하더라도, 제목/출처/원문 보존은 문서 단위가 필요하다.
public record Document(
    UUID id,
    String title,
    String source,
    String content,
    List<Double> embedding,
    DocumentStatus status,
    Instant createdAt
) {
}
