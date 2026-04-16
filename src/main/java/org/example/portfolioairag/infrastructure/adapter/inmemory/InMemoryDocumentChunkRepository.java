package org.example.portfolioairag.infrastructure.adapter.inmemory;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.example.portfolioairag.application.port.out.DocumentChunkRepositoryPort;
import org.example.portfolioairag.domain.model.DocumentChunk;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(name = "app.rag.provider.mode", havingValue = "stub", matchIfMissing = true)
// stub 모드의 청크 저장소다.
// 문서와 청크를 분리한 구조를 live와 동일하게 유지하기 위해 별도 저장소를 둔다.
public class InMemoryDocumentChunkRepository implements DocumentChunkRepositoryPort {

  private final Map<String, DocumentChunk> chunks = new ConcurrentHashMap<>();

  @Override
  public void saveAll(List<DocumentChunk> chunks) {
    chunks.forEach(chunk -> this.chunks.put(chunk.id().toString(), chunk));
  }

  @Override
  public List<DocumentChunk> findAll() {
    return chunks.values().stream()
        .sorted(Comparator.comparing(DocumentChunk::createdAt).thenComparing(DocumentChunk::chunkIndex))
        .toList();
  }
}
