package org.example.portfolioairag.infrastructure.config;

import org.example.portfolioairag.application.port.in.RegisterDocumentUseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "app.rag.provider.mode", havingValue = "stub", matchIfMissing = true)
public class SeedDataConfig {

  @Bean
  CommandLineRunner seedDocuments(RegisterDocumentUseCase registerDocumentUseCase) {
    return args -> {
      if (args.length > 0) {
        return;
      }

      registerDocumentUseCase.register(
          "RAG Architecture Overview",
          "README.md",
          "RAG 시스템은 사용자 질문을 임베딩으로 변환하고 벡터 검색을 수행한 뒤 관련 컨텍스트를 조합해 LLM에게 전달한다."
      );
      registerDocumentUseCase.register(
          "Infrastructure Plan",
          "README.md",
          "인프라 계층은 PostgreSQL pgvector, OpenAI 또는 Codex, S3 문서 저장소, Redis 캐시, Async Worker로 구성된다."
      );
    };
  }
}
