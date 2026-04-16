package org.example.portfolioairag.infrastructure.adapter.inmemory;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.example.portfolioairag.application.port.out.DocumentRepositoryPort;
import org.example.portfolioairag.domain.model.Document;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(name = "app.rag.provider.mode", havingValue = "stub", matchIfMissing = true)
// stub 모드에서 문서 원문을 보관하는 저장소다.
// 외부 DB 없이도 등록/조회/검색 흐름을 끝까지 확인할 수 있게 한다.
public class InMemoryDocumentRepository implements DocumentRepositoryPort {

  private final Map<String, Document> documents = new ConcurrentHashMap<>();

  @Override
  public Document save(Document document) {
    documents.put(document.id().toString(), document);
    return document;
  }

  @Override
  public List<Document> findAll() {
    return documents.values().stream()
        .sorted(Comparator.comparing(Document::createdAt).reversed())
        .toList();
  }
}
