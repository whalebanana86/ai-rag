package org.example.portfolioairag.application.port.in;

import org.example.portfolioairag.domain.model.RagAnswer;

public interface QueryKnowledgeUseCase {

  RagAnswer query(String question, int topK);
}
