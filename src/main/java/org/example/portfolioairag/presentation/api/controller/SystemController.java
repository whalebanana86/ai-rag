package org.example.portfolioairag.presentation.api.controller;

import java.util.List;
import org.example.portfolioairag.presentation.api.response.SystemOverviewResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system")
// 운영 기능이 아니라 상태 확인과 구조 설명용 엔드포인트다.
// 헬스체크, 데모, docker healthcheck에 가볍게 사용할 수 있다.
public class SystemController {

  @GetMapping("/overview")
  public SystemOverviewResponse overview() {
    return new SystemOverviewResponse(
        "AI RAG Knowledge System",
        List.of("presentation", "application", "domain", "infrastructure"),
        List.of("PostgreSQL (pgvector)", "Google Gemini", "S3", "Redis", "Async Worker"),
        List.of("Embedding 생성", "Vector Search (Top-K)", "Context 조합", "LLM Prompt", "Response 반환")
    );
  }
}
