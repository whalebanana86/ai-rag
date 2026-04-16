AI RAG 기반 Knowledge System

문서를 저장하고, 청크 단위로 검색하고, Gemini 또는 OpenAI를 통해 근거 기반 답변을 생성하는 Spring Boot RAG 서비스다.

## 구조

전체 아키텍처
```text
[Client]
  ↓
[API Server (Spring Boot)]
  ↓
[Application Layer (UseCase)]
  ↓
[Domain Layer]
  ↓
[Infrastructure Layer]
  ├─ PostgreSQL (pgvector)
  ├─ Google Gemini / OpenAI
  ├─ S3 (향후 문서 저장)
  ├─ Redis (향후 캐시)
  └─ Async Worker (향후 임베딩 비동기화)
```

RAG 질의 흐름
```text
User Question
  ↓
Embedding 생성
  ↓
Vector Search (Top-K)
  ↓
Context 조합
  ↓
LLM Prompt
  ↓
Response 반환
```

## 실행 모드

- `app.rag.provider.mode=stub`
  외부 AI/DB 없이 메모리 기반으로 동작
- `app.rag.provider.mode=live`
  PostgreSQL + pgvector + 실제 AI provider 사용

## 지원 기능

- 문서 직접 등록: `POST /api/v1/documents`
- 파일 업로드 등록: `POST /api/v1/documents/upload`
- 문서 목록 조회: `GET /api/v1/documents`
- 시스템 개요 조회: `GET /api/v1/system/overview`
- RAG 질의: `POST /api/v1/rag/query`

추가 구현 상태:
- 긴 문서는 약 `800`자 단위로 자동 청킹
- 검색은 `document_chunks` 기준으로 수행
- `pdf`, `md`, `txt` 업로드 지원
- 질의 처리 단계별 타이밍 로그 지원

## Docker Compose

로컬 실행 파일:
- [compose.yaml](/Users/kjw/IdeaProjects/portfolio-airag/compose.yaml)

예시 환경 파일:
- [.env.example](/Users/kjw/IdeaProjects/portfolio-airag/.env.example)
- [.env.openai.example](/Users/kjw/IdeaProjects/portfolio-airag/.env.openai.example)
- [.env.gemini.example](/Users/kjw/IdeaProjects/portfolio-airag/.env.gemini.example)

기본 stub 실행:
```bash
cp .env.example .env
docker compose up --build
```

OpenAI live 실행:
```bash
cp .env.openai.example .env
# .env에서 AI_API_KEY 입력
docker compose up --build
```

Gemini live 실행:
```bash
cp .env.gemini.example .env
# .env에서 AI_API_KEY 입력
docker compose up --build
```

중지:
```bash
docker compose down
```

데이터까지 삭제:
```bash
docker compose down -v
```

## 로컬 실행

OpenAI:
```bash
export OPENAI_API_KEY=your_key_here
./gradlew bootRun --args='--app.rag.provider.mode=live --app.rag.ai.provider=openai --spring.datasource.url=jdbc:postgresql://localhost:5432/portfolio_airag --spring.datasource.username=postgres --spring.datasource.password=postgres'
```

Gemini:
```bash
export GEMINI_API_KEY=your_key_here
./gradlew bootRun --args='--app.rag.provider.mode=live --app.rag.ai.provider=gemini --app.rag.ai.base-url=https://generativelanguage.googleapis.com/v1beta --app.rag.ai.embedding-model=gemini-embedding-001 --app.rag.ai.embedding-dimensions=1536 --app.rag.ai.response-model=gemini-2.5-flash --spring.datasource.url=jdbc:postgresql://localhost:5432/portfolio_airag --spring.datasource.username=postgres --spring.datasource.password=postgres'
```

## API 예시

문서 직접 등록:
```bash
curl -X POST http://localhost:8081/api/v1/documents \
  -H 'Content-Type: application/json' \
  -d '{
    "title": "환불 정책",
    "source": "manual/refund-policy",
    "content": "결제 후 7일 이내에는 미사용 건에 한해 환불 가능하다."
  }'
```

파일 업로드:
```bash
curl -X POST http://localhost:8081/api/v1/documents/upload \
  -F "file=@./docs/guide.pdf" \
  -F "title=Guide PDF" \
  -F "source=upload/guide.pdf"
```

질의:
```bash
curl -X POST http://localhost:8081/api/v1/rag/query \
  -H 'Content-Type: application/json' \
  -d '{
    "question": "환불은 언제까지 가능한가?",
    "topK": 3
  }'
```

## Live E2E 검증

```bash
cp .env.gemini.example .env
# 또는 cp .env.openai.example .env
# .env에서 AI_API_KEY 채우기
docker compose up --build -d
bash scripts/e2e-live.sh
```

옵션:
- `BASE_URL=http://localhost:8081 bash scripts/e2e-live.sh`
- `TIMEOUT_SECONDS=180 bash scripts/e2e-live.sh`
- `DOCKER_BIN=/Applications/Docker.app/Contents/Resources/bin/docker USE_DOCKER_EXEC=true bash scripts/e2e-live.sh`

## 성능 참고

- 질의 경로에는 단계별 타이밍 로그가 들어간다.
- 로그 예시:

```text
rag.query timing questionChars=8 topK=3 embeddingMs=782 searchMs=17 answerMs=5393 totalMs=6193 contextCount=3 contextChars=660
```

해석:
- `embeddingMs`: 질문 임베딩 시간
- `searchMs`: pgvector 검색 시간
- `answerMs`: 최종 AI 응답 생성 시간
- `contextCount`: 검색된 청크 수
- `contextChars`: 모델에 전달된 총 snippet 길이

## 기술 메모

- Gemini 연동은 Google AI Studio API 키 + `https://generativelanguage.googleapis.com/v1beta` 기준
- OpenAI는 `/responses`, Gemini는 `generateContent` / `embedContent` 사용
- Gemini 임베딩 기본 차원은 `1536`
  `3072`는 pgvector `hnsw` 인덱스 제한(2000차원)을 초과하므로 기본 스키마와 바로 호환되지 않음
- Gemini Google AI Studio API 키 생성하기: https://aistudio.google.com/api-keys

## 문서

- 구현 배경과 설계 이유: [IMPLEMENTATION_SUMMARY.md](/Users/kjw/IdeaProjects/portfolio-airag/IMPLEMENTATION_SUMMARY.md)
