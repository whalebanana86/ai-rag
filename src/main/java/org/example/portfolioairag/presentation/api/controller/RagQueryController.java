package org.example.portfolioairag.presentation.api.controller;

import jakarta.validation.Valid;
import org.example.portfolioairag.application.port.in.QueryKnowledgeUseCase;
import org.example.portfolioairag.presentation.api.request.RagQueryRequest;
import org.example.portfolioairag.presentation.api.response.RagQueryResponse;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/rag")
// 질문 입력을 받아 RAG 유스케이스로 전달하는 진입점이다.
// HTTP 계층은 얇게 유지하고 실제 오케스트레이션은 서비스 계층으로 넘긴다.
public class RagQueryController {

  private final QueryKnowledgeUseCase queryKnowledgeUseCase;

  public RagQueryController(QueryKnowledgeUseCase queryKnowledgeUseCase) {
    this.queryKnowledgeUseCase = queryKnowledgeUseCase;
  }

  @PostMapping("/query")
  public RagQueryResponse query(@RequestBody @Valid RagQueryRequest request) {
    return RagQueryResponse.from(
        queryKnowledgeUseCase.query(request.question(), request.topK())
    );
  }
}
