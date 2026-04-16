package org.example.portfolioairag.presentation.api.response;

import java.time.Instant;
import java.util.UUID;
import org.example.portfolioairag.domain.model.Document;

public record DocumentResponse(
    UUID id,
    String title,
    String source,
    String status,
    Instant createdAt
) {
  public static DocumentResponse from(Document document) {
    return new DocumentResponse(
        document.id(),
        document.title(),
        document.source(),
        document.status().name(),
        document.createdAt()
    );
  }
}
