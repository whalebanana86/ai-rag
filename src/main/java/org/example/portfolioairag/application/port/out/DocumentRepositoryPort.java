package org.example.portfolioairag.application.port.out;

import java.util.List;
import org.example.portfolioairag.domain.model.Document;

public interface DocumentRepositoryPort {

  Document save(Document document);

  List<Document> findAll();
}
