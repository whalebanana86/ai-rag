package org.example.portfolioairag.infrastructure.adapter.postgres;

import com.pgvector.PGvector;
import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;
import org.example.portfolioairag.application.port.out.DocumentChunkRepositoryPort;
import org.example.portfolioairag.domain.model.DocumentChunk;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(name = "app.rag.provider.mode", havingValue = "live")
// 검색 품질을 위한 청크 전용 저장소다.
// 청크는 문서 원문과 분리해서 저장해야 긴 문서를 더 잘 찾을 수 있다.
public class PostgresDocumentChunkRepository implements DocumentChunkRepositoryPort {

  private final JdbcTemplate jdbcTemplate;

  public PostgresDocumentChunkRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @Override
  public void saveAll(List<DocumentChunk> chunks) {
    // 문서 등록 시 청크 수가 여러 개 생기므로 batch insert로 저장 비용을 줄인다.
    jdbcTemplate.batchUpdate("""
            INSERT INTO document_chunks (id, document_id, chunk_index, content, embedding, created_at)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
              document_id = EXCLUDED.document_id,
              chunk_index = EXCLUDED.chunk_index,
              content = EXCLUDED.content,
              embedding = EXCLUDED.embedding,
              created_at = EXCLUDED.created_at
            """,
        chunks,
        chunks.size(),
        (ps, chunk) -> {
          ps.setObject(1, chunk.id());
          ps.setObject(2, chunk.documentId());
          ps.setInt(3, chunk.chunkIndex());
          ps.setString(4, chunk.content());
          ps.setObject(5, new PGvector(PostgresDocumentRepository.toFloatArray(chunk.embedding())));
          ps.setTimestamp(6, Timestamp.from(chunk.createdAt()));
        });
  }

  @Override
  public List<DocumentChunk> findAll() {
    // 운영 질의에서는 직접 쓰지 않지만, stub 경로와 관리/디버깅 용도를 위해 제공한다.
    return jdbcTemplate.query("""
            SELECT id, document_id, chunk_index, content, created_at
            FROM document_chunks
            ORDER BY created_at DESC, chunk_index ASC
            """,
        (rs, rowNum) -> new DocumentChunk(
            UUID.fromString(rs.getString("id")),
            UUID.fromString(rs.getString("document_id")),
            rs.getInt("chunk_index"),
            rs.getString("content"),
            List.of(),
            rs.getTimestamp("created_at").toInstant()
        ));
  }
}
