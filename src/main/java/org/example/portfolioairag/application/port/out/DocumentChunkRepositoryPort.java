package org.example.portfolioairag.application.port.out;

import java.util.List;
import org.example.portfolioairag.domain.model.DocumentChunk;

public interface DocumentChunkRepositoryPort {

  void saveAll(List<DocumentChunk> chunks);

  List<DocumentChunk> findAll();
}
