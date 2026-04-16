package org.example.portfolioairag;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PortfolioAiragApplicationTests {

  @Value("${local.server.port}")
  private int port;

  @Test
  void contextLoads() {
    assertThat(port).isPositive();
  }

  @Test
  void shouldRegisterAndListDocuments() {
    RestClient restClient = RestClient.builder()
        .baseUrl("http://localhost:" + port)
        .build();

    String created = restClient.post()
        .uri("/api/v1/documents")
        .contentType(MediaType.APPLICATION_JSON)
        .body("""
            {
              "title": "Cache Strategy",
              "source": "manual",
              "content": "Redis cache stores hot responses for repeated RAG queries."
            }
            """)
        .retrieve()
        .body(String.class);

    String listed = restClient.get()
        .uri("/api/v1/documents")
        .retrieve()
        .body(String.class);

    assertThat(created).contains("Cache Strategy");
    assertThat(created).contains("AVAILABLE");
    assertThat(listed).contains("Cache Strategy");
  }

  @Test
  void shouldAnswerRagQueryFromRegisteredKnowledge() {
    RestClient restClient = RestClient.builder()
        .baseUrl("http://localhost:" + port)
        .build();

    restClient.post()
        .uri("/api/v1/documents")
        .contentType(MediaType.APPLICATION_JSON)
        .body("""
            {
              "title": "Vector Search",
              "source": "manual",
              "content": "Vector search retrieves top matching chunks from pgvector before LLM prompting."
            }
            """)
        .retrieve()
        .toBodilessEntity();

    String response = restClient.post()
        .uri("/api/v1/rag/query")
        .contentType(MediaType.APPLICATION_JSON)
        .body("""
            {
              "question": "How does vector search work?",
              "topK": 3
            }
            """)
        .retrieve()
        .body(String.class);

    assertThat(response).contains("Vector Search");
    assertThat(response).contains("질문: How does vector search work?");
  }
}
