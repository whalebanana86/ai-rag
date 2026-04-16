package org.example.portfolioairag.application.port.in;

import org.example.portfolioairag.domain.model.Document;

public interface RegisterDocumentUseCase {

  Document register(String title, String source, String content);
}
