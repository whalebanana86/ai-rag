package org.example.portfolioairag.infrastructure.adapter.postgres;

import com.pgvector.PGvector;
import java.util.List;
import java.util.UUID;
import org.example.portfolioairag.application.port.out.KnowledgeSearchPort;
import org.example.portfolioairag.domain.model.RetrievedContext;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.rag.provider.mode", havingValue = "live")
// 실제 질의 경로의 검색 어댑터다.
// 문서 전체가 아니라 document_chunks 대상으로 cosine distance 검색을 수행한다.
public class PgVectorKnowledgeSearchAdapter implements KnowledgeSearchPort {

  private final JdbcTemplate jdbcTemplate;

  public PgVectorKnowledgeSearchAdapter(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @Override
  public List<RetrievedContext> search(List<Double> queryEmbedding, String question, int topK) {
    PGvector vector = new PGvector(PostgresDocumentRepository.toFloatArray(queryEmbedding));

    // 검색 단위는 청크지만, 응답에는 문서 메타데이터가 필요하므로 documents와 join한다.
    return jdbcTemplate.query("""
            SELECT
              d.id,
              d.title,
              d.source,
              dc.content,
              1 - (dc.embedding <=> ?) AS score
            FROM document_chunks dc
            JOIN documents d ON d.id = dc.document_id
            ORDER BY dc.embedding <=> ?
            LIMIT ?
            """,
        (rs, rowNum) -> new RetrievedContext(
            UUID.fromString(rs.getString("id")),
            rs.getString("title"),
            rs.getString("source"),
            buildSnippet(rs.getString("content")),
            rs.getDouble("score")
        ),
        vector,
        vector,
        topK
    );
  }

  private String buildSnippet(String content) {
    // 우선은 단순 잘라내기만 적용하고, 이후 score 기준이나 강조 처리로 확장할 수 있다.
    return content.length() <= 220 ? content : content.substring(0, 220);
  }
}
