package org.example.portfolioairag.application.port.in;

import java.util.List;
import org.example.portfolioairag.domain.model.Document;

public interface ListDocumentsUseCase {

  List<Document> list();
}
