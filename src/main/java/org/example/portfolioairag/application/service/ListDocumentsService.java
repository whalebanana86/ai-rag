package org.example.portfolioairag.application.service;

import java.util.List;
import org.example.portfolioairag.application.port.in.ListDocumentsUseCase;
import org.example.portfolioairag.application.port.out.DocumentRepositoryPort;
import org.example.portfolioairag.domain.model.Document;
import org.springframework.stereotype.Service;

@Service
public class ListDocumentsService implements ListDocumentsUseCase {

  private final DocumentRepositoryPort documentRepository;

  public ListDocumentsService(DocumentRepositoryPort documentRepository) {
    this.documentRepository = documentRepository;
  }

  @Override
  public List<Document> list() {
    return documentRepository.findAll();
  }
}
