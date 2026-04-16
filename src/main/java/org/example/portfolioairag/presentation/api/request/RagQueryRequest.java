package org.example.portfolioairag.presentation.api.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

// 질의 요청 DTO다.
// topK를 1~10으로 제한해 과도한 컨텍스트 확장을 막고 응답 지연을 제어한다.
public record RagQueryRequest(
    @NotBlank String question,
    @Min(1) @Max(10) int topK
) {
}
