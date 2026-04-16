package org.example.portfolioairag.application.service;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.example.portfolioairag.application.port.in.QueryKnowledgeUseCase;
import org.example.portfolioairag.application.port.out.AnswerGenerationPort;
import org.example.portfolioairag.application.port.out.EmbeddingPort;
import org.example.portfolioairag.application.port.out.KnowledgeSearchPort;
import org.example.portfolioairag.domain.model.RagAnswer;
import org.example.portfolioairag.domain.model.RetrievedContext;
import org.springframework.stereotype.Service;

@Service
// 질의 경로의 오케스트레이션 계층이다.
// 임베딩 -> 벡터 검색 -> 답변 생성 순서를 고정하고,
// 병목 확인을 위해 단계별 타이밍을 한 곳에서 로깅한다.
public class QueryKnowledgeService implements QueryKnowledgeUseCase {

  private static final Logger log = LoggerFactory.getLogger(QueryKnowledgeService.class);

  private final EmbeddingPort embeddingPort;
  private final KnowledgeSearchPort knowledgeSearchPort;
  private final AnswerGenerationPort answerGenerationPort;

  public QueryKnowledgeService(
      EmbeddingPort embeddingPort,
      KnowledgeSearchPort knowledgeSearchPort,
      AnswerGenerationPort answerGenerationPort
  ) {
    this.embeddingPort = embeddingPort;
    this.knowledgeSearchPort = knowledgeSearchPort;
    this.answerGenerationPort = answerGenerationPort;
  }

  @Override
  public RagAnswer query(String question, int topK) {
    long startedAt = System.nanoTime();

    // 검색 성능 문제를 분리해서 보기 위해 임베딩/검색/생성 시간을 각각 측정한다.
    long embeddingStartedAt = System.nanoTime();
    List<Double> queryEmbedding = embeddingPort.embed(question);
    long embeddingElapsedMs = elapsedMs(embeddingStartedAt);

    long searchStartedAt = System.nanoTime();
    List<RetrievedContext> contexts = knowledgeSearchPort.search(queryEmbedding, question, topK);
    long searchElapsedMs = elapsedMs(searchStartedAt);

    int contextCount = contexts.size();
    int contextChars = contexts.stream()
        .map(RetrievedContext::snippet)
        .filter(snippet -> snippet != null)
        .mapToInt(String::length)
        .sum();

    long answerStartedAt = System.nanoTime();
    RagAnswer answer = answerGenerationPort.generate(question, contexts);
    long answerElapsedMs = elapsedMs(answerStartedAt);
    long totalElapsedMs = elapsedMs(startedAt);

    log.info(
        "rag.query timing questionChars={} topK={} embeddingMs={} searchMs={} answerMs={} totalMs={} contextCount={} contextChars={}",
        question.length(),
        topK,
        embeddingElapsedMs,
        searchElapsedMs,
        answerElapsedMs,
        totalElapsedMs,
        contextCount,
        contextChars
    );

    return answer;
  }

  private long elapsedMs(long startedAt) {
    return (System.nanoTime() - startedAt) / 1_000_000L;
  }
}
