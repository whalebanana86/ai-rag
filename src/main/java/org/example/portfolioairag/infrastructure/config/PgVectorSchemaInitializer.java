package org.example.portfolioairag.infrastructure.config;

import java.sql.SQLException;
import org.springframework.dao.DataAccessException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.rag.provider.mode", havingValue = "live")
// 로컬 개발/실행 편의를 위해 필요한 pgvector 스키마를 앱 시작 시 자동으로 맞춘다.
// 대신 벡터 차원은 자동 변경하지 않고 명시적으로 실패시켜 잘못된 검색 인덱스를 막는다.
public class PgVectorSchemaInitializer {

  private final JdbcTemplate jdbcTemplate;
  private final RagProviderProperties properties;

  public PgVectorSchemaInitializer(
      JdbcTemplate jdbcTemplate,
      RagProviderProperties properties
  ) {
    this.jdbcTemplate = jdbcTemplate;
    this.properties = properties;
  }

  @EventListener(ApplicationReadyEvent.class)
  public void initialize() throws SQLException {
    jdbcTemplate.execute("CREATE EXTENSION IF NOT EXISTS vector");
    jdbcTemplate.execute("""
        CREATE TABLE IF NOT EXISTS documents (
          id UUID PRIMARY KEY,
          title TEXT NOT NULL,
          source TEXT NOT NULL,
          content TEXT NOT NULL,
          embedding vector(%d) NOT NULL,
          status VARCHAR(32) NOT NULL,
          created_at TIMESTAMPTZ NOT NULL
        )
        """.formatted(properties.getAi().getEmbeddingDimensions()));
    validateEmbeddingDimension();
    jdbcTemplate.execute("""
        CREATE TABLE IF NOT EXISTS document_chunks (
          id UUID PRIMARY KEY,
          document_id UUID NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
          chunk_index INTEGER NOT NULL,
          content TEXT NOT NULL,
          embedding vector(%d) NOT NULL,
          created_at TIMESTAMPTZ NOT NULL
        )
        """.formatted(properties.getAi().getEmbeddingDimensions()));
    validateChunkEmbeddingDimension();
    // HNSW는 검색 속도 이득이 크기 때문에 기본 인덱스로 사용한다.
    // 다만 차원 제한이 있으므로 embedding 차원을 함께 관리해야 한다.
    jdbcTemplate.execute("""
        CREATE INDEX IF NOT EXISTS documents_embedding_hnsw_idx
        ON documents USING hnsw (embedding vector_cosine_ops)
        """);
    jdbcTemplate.execute("""
        CREATE INDEX IF NOT EXISTS document_chunks_embedding_hnsw_idx
        ON document_chunks USING hnsw (embedding vector_cosine_ops)
        """);
  }

  private void validateEmbeddingDimension() {
    String formattedType;
    try {
      formattedType = jdbcTemplate.queryForObject("""
          SELECT format_type(a.atttypid, a.atttypmod)
          FROM pg_attribute a
          JOIN pg_class c ON a.attrelid = c.oid
          JOIN pg_namespace n ON c.relnamespace = n.oid
          WHERE c.relname = 'documents'
            AND n.nspname = current_schema()
            AND a.attname = 'embedding'
            AND a.attnum > 0
            AND NOT a.attisdropped
          """, String.class);
    } catch (DataAccessException exception) {
      throw new IllegalStateException("Failed to inspect documents.embedding column type", exception);
    }

    String expectedType = "vector(" + properties.getAi().getEmbeddingDimensions() + ")";
    if (formattedType != null && !expectedType.equals(formattedType)) {
      // 기존 임베딩과 현재 임베딩 공간이 다르면 자동 변환보다 명시적 재생성이 안전하다.
      throw new IllegalStateException("""
          Existing documents.embedding column uses %s but the current AI provider is configured for %s.
          This usually means the database volume still contains embeddings from a previous provider/model.
          Recreate the local database volume with:
            docker compose down -v
            docker compose up --build -d
          """.formatted(formattedType, expectedType));
    }
  }

  private void validateChunkEmbeddingDimension() {
    String formattedType = jdbcTemplate.queryForObject("""
        SELECT format_type(a.atttypid, a.atttypmod)
        FROM pg_attribute a
        JOIN pg_class c ON a.attrelid = c.oid
        JOIN pg_namespace n ON c.relnamespace = n.oid
        WHERE c.relname = 'document_chunks'
          AND n.nspname = current_schema()
          AND a.attname = 'embedding'
          AND a.attnum > 0
          AND NOT a.attisdropped
        """, String.class);

    String expectedType = "vector(" + properties.getAi().getEmbeddingDimensions() + ")";
    if (formattedType != null && !expectedType.equals(formattedType)) {
      throw new IllegalStateException("""
          Existing document_chunks.embedding column uses %s but the current AI provider is configured for %s.
          Recreate the local database volume with:
            docker compose down -v
            docker compose up --build -d
          """.formatted(formattedType, expectedType));
    }
  }
}
