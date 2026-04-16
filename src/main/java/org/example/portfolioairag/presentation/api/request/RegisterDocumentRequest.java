package org.example.portfolioairag.presentation.api.request;

import jakarta.validation.constraints.NotBlank;

// 텍스트 직접 등록용 요청 DTO다.
// 최소 필드만 강제하고, 실제 저장/청킹/임베딩은 서비스 계층으로 넘긴다.
public record RegisterDocumentRequest(
    @NotBlank String title,
    @NotBlank String source,
    @NotBlank String content
) {
}
