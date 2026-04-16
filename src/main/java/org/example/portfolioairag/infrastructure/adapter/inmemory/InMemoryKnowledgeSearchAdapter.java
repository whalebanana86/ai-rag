package org.example.portfolioairag.infrastructure.adapter.inmemory;

import java.util.List;
import java.util.Locale;
import org.example.portfolioairag.application.port.out.DocumentChunkRepositoryPort;
import org.example.portfolioairag.application.port.out.DocumentRepositoryPort;
import org.example.portfolioairag.application.port.out.KnowledgeSearchPort;
import org.example.portfolioairag.domain.model.DocumentChunk;
import org.example.portfolioairag.domain.model.Document;
import org.example.portfolioairag.domain.model.RetrievedContext;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.rag.provider.mode", havingValue = "stub", matchIfMissing = true)
// stub 모드용 인메모리 검색 어댑터다.
// live와 같은 청크 검색 흐름을 유지해서 개발 시 코드 경로 차이를 줄인다.
public class InMemoryKnowledgeSearchAdapter implements KnowledgeSearchPort {

  private final DocumentRepositoryPort documentRepository;
  private final DocumentChunkRepositoryPort documentChunkRepository;

  public InMemoryKnowledgeSearchAdapter(
      DocumentRepositoryPort documentRepository,
      DocumentChunkRepositoryPort documentChunkRepository
  ) {
    this.documentRepository = documentRepository;
    this.documentChunkRepository = documentChunkRepository;
  }

  @Override
  public List<RetrievedContext> search(List<Double> queryEmbedding, String question, int topK) {
    String normalizedQuestion = question.toLowerCase(Locale.ROOT);

    return documentChunkRepository.findAll().stream()
        .map(chunk -> toContext(chunk, normalizedQuestion, cosineSimilarity(queryEmbedding, chunk.embedding())))
        .filter(context -> context.score() > 0.0d)
        .sorted((left, right) -> Double.compare(right.score(), left.score()))
        .limit(topK)
        .toList();
  }

  private RetrievedContext toContext(DocumentChunk chunk, String normalizedQuestion, double score) {
    // chunk 검색 결과에 문서 메타데이터를 다시 붙여 live 응답 구조와 맞춘다.
    Document document = documentRepository.findAll().stream()
        .filter(candidate -> candidate.id().equals(chunk.documentId()))
        .findFirst()
        .orElseThrow();
    String snippet = buildSnippet(chunk.content(), normalizedQuestion);
    return new RetrievedContext(document.id(), document.title(), document.source(), snippet, score);
  }

  private String buildSnippet(String content, String question) {
    String normalizedContent = content.toLowerCase(Locale.ROOT);
    int matchIndex = normalizedContent.indexOf(question.split("\\s+")[0].toLowerCase(Locale.ROOT));
    int start = Math.max(0, matchIndex >= 0 ? matchIndex - 30 : 0);
    int end = Math.min(content.length(), start + 180);
    return content.substring(start, end);
  }

  private double cosineSimilarity(List<Double> left, List<Double> right) {
    double sum = 0.0d;
    int size = Math.min(left.size(), right.size());

    for (int index = 0; index < size; index++) {
      sum += left.get(index) * right.get(index);
    }

    return sum;
  }
}
