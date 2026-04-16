package org.example.portfolioairag.infrastructure.adapter.postgres;

import com.pgvector.PGvector;
import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;
import org.example.portfolioairag.application.port.out.DocumentRepositoryPort;
import org.example.portfolioairag.domain.model.Document;
import org.example.portfolioairag.domain.model.DocumentStatus;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(name = "app.rag.provider.mode", havingValue = "live")
// 원문 문서 저장소다.
// 검색은 청크 테이블이 담당하지만, 제목/출처/원문 같은 관리 정보는 문서 테이블에 남긴다.
public class PostgresDocumentRepository implements DocumentRepositoryPort {

  private static final RowMapper<Document> DOCUMENT_ROW_MAPPER = (rs, rowNum) -> new Document(
      UUID.fromString(rs.getString("id")),
      rs.getString("title"),
      rs.getString("source"),
      rs.getString("content"),
      List.of(),
      DocumentStatus.valueOf(rs.getString("status")),
      rs.getTimestamp("created_at").toInstant()
  );

  private final JdbcTemplate jdbcTemplate;

  public PostgresDocumentRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @Override
  public Document save(Document document) {
    // 문서 등록을 재시도할 수 있게 upsert 형태로 저장한다.
    jdbcTemplate.update("""
            INSERT INTO documents (id, title, source, content, embedding, status, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
              title = EXCLUDED.title,
              source = EXCLUDED.source,
              content = EXCLUDED.content,
              embedding = EXCLUDED.embedding,
              status = EXCLUDED.status,
              created_at = EXCLUDED.created_at
            """,
        document.id(),
        document.title(),
        document.source(),
        document.content(),
        new PGvector(toFloatArray(document.embedding())),
        document.status().name(),
        Timestamp.from(document.createdAt())
    );
    return document;
  }

  @Override
  public List<Document> findAll() {
    // 관리용 조회 성격이 강하므로 최신 등록순으로 정렬한다.
    return jdbcTemplate.query(
        "SELECT id, title, source, content, status, created_at FROM documents ORDER BY created_at DESC",
        DOCUMENT_ROW_MAPPER
    );
  }

  static float[] toFloatArray(List<Double> values) {
    float[] result = new float[values.size()];
    for (int index = 0; index < values.size(); index++) {
      result[index] = values.get(index).floatValue();
    }
    return result;
  }
}
