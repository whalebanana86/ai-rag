package org.example.portfolioairag.domain.model;

import java.util.List;

// 최종 응답과 근거 컨텍스트를 함께 묶는 모델이다.
// 답변만 주지 않고 어떤 문서를 근거로 썼는지 같이 전달하기 위해 분리했다.
public record RagAnswer(
    String answer,
    List<RetrievedContext> contexts
) {
}
