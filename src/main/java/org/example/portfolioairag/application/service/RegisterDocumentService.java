package org.example.portfolioairag.application.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.example.portfolioairag.application.port.in.RegisterDocumentUseCase;
import org.example.portfolioairag.application.port.out.DocumentChunkRepositoryPort;
import org.example.portfolioairag.application.port.out.DocumentRepositoryPort;
import org.example.portfolioairag.application.port.out.EmbeddingPort;
import org.example.portfolioairag.domain.model.DocumentChunk;
import org.example.portfolioairag.domain.model.Document;
import org.example.portfolioairag.domain.model.DocumentStatus;
import org.springframework.stereotype.Service;

@Service
// 문서 등록 시 원문 저장과 검색용 청크 인덱싱을 함께 처리한다.
// 원문과 청크를 분리한 이유는 관리 대상 문서와 검색 대상 문서를 다르게 가져가기 위해서다.
public class RegisterDocumentService implements RegisterDocumentUseCase {

  private final DocumentRepositoryPort documentRepository;
  private final DocumentChunkRepositoryPort documentChunkRepository;
  private final EmbeddingPort embeddingPort;
  private final TextChunker textChunker;

  public RegisterDocumentService(
      DocumentRepositoryPort documentRepository,
      DocumentChunkRepositoryPort documentChunkRepository,
      EmbeddingPort embeddingPort,
      TextChunker textChunker
  ) {
    this.documentRepository = documentRepository;
    this.documentChunkRepository = documentChunkRepository;
    this.embeddingPort = embeddingPort;
    this.textChunker = textChunker;
  }

  @Override
  public Document register(String title, String source, String content) {
    UUID documentId = UUID.randomUUID();
    Instant now = Instant.now();
    List<Double> documentEmbedding = embeddingPort.embed(content);
    Document document = new Document(
        documentId,
        title,
        source,
        content,
        documentEmbedding,
        DocumentStatus.AVAILABLE,
        now
    );

    Document savedDocument = documentRepository.save(document);
    // 긴 문서를 그대로 임베딩하면 검색 정확도가 떨어지므로,
    // 저장 시점에 청크로 분할하고 청크별 임베딩을 같이 만든다.
    List<String> chunkTexts = textChunker.chunk(content);
    List<DocumentChunk> indexedChunks = java.util.stream.IntStream.range(0, chunkTexts.size())
        .mapToObj(index -> {
          String chunk = chunkTexts.get(index);
          return new DocumentChunk(
              UUID.randomUUID(),
              documentId,
              index,
              chunk,
              embeddingPort.embed(chunk),
              now
          );
        })
        .toList();
    documentChunkRepository.saveAll(indexedChunks);
    return savedDocument;
  }
}
