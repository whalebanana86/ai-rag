package org.example.portfolioairag.application.port.out;

import java.util.List;
import org.example.portfolioairag.domain.model.RagAnswer;
import org.example.portfolioairag.domain.model.RetrievedContext;

public interface AnswerGenerationPort {

  RagAnswer generate(String question, List<RetrievedContext> contexts);
}
