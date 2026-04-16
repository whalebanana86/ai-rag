package org.example.portfolioairag.infrastructure.adapter.inmemory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.example.portfolioairag.application.port.out.EmbeddingPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.rag.provider.mode", havingValue = "stub", matchIfMissing = true)
// 외부 AI 없이도 흐름을 검증할 수 있게 만든 해시 기반 임베딩 스텁이다.
// 의미 품질은 낮지만 "같은 단어가 비슷한 벡터를 만든다"는 최소 성질은 유지한다.
public class StubEmbeddingAdapter implements EmbeddingPort {

  private static final int VECTOR_SIZE = 16;

  @Override
  public List<Double> embed(String text) {
    double[] vector = new double[VECTOR_SIZE];

    // 토큰 해시를 고정 길이 버킷에 누적하는 단순 방식으로 테스트용 벡터를 만든다.
    Arrays.stream(text.toLowerCase().split("\\W+"))
        .filter(token -> !token.isBlank())
        .forEach(token -> {
          int bucket = Math.floorMod(token.hashCode(), VECTOR_SIZE);
          vector[bucket] += 1.0d;
        });

    double magnitude = 0.0d;
    for (double value : vector) {
      magnitude += value * value;
    }

    magnitude = Math.sqrt(magnitude);
    List<Double> normalized = new ArrayList<>(VECTOR_SIZE);
    for (double value : vector) {
      normalized.add(magnitude == 0.0d ? 0.0d : value / magnitude);
    }

    return normalized;
  }
}
