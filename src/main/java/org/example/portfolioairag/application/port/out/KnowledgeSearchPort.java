package org.example.portfolioairag.application.port.out;

import java.util.List;
import org.example.portfolioairag.domain.model.RetrievedContext;

public interface KnowledgeSearchPort {

  List<RetrievedContext> search(List<Double> queryEmbedding, String question, int topK);
}
