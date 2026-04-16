# Implementation Summary

## 목적

이 프로젝트는 단순한 챗봇이 아니라, 등록된 문서를 근거로 답변하는 `RAG(Retrieval-Augmented Generation)` 시스템을 만드는 것을 목표로 한다.
핵심은 아래 두 가지다.

- 문서를 저장하고 검색 가능한 형태로 인덱싱한다.
- 질문이 들어오면 관련 문서를 찾아 AI에게 근거와 함께 답변하게 한다.

이 문서는 현재까지 어떤 작업을 했는지, 왜 그렇게 했는지, 왜 필요한지를 정리한 것이다.

## 1. 기본 Spring Boot RAG 스캐폴드 구성

### 무엇을 했나

- Spring Boot 프로젝트를 `presentation / application / domain / infrastructure` 계층으로 정리했다.
- 문서 등록, 문서 조회, RAG 질의 API를 만들었다.
- 초기에 외부 서비스 없이도 동작하도록 `stub` 모드를 만들었다.

주요 파일:

- [src/main/java/org/example/portfolioairag/presentation/api/controller/DocumentController.java](/Users/kjw/IdeaProjects/portfolio-airag/src/main/java/org/example/portfolioairag/presentation/api/controller/DocumentController.java)
- [src/main/java/org/example/portfolioairag/presentation/api/controller/RagQueryController.java](/Users/kjw/IdeaProjects/portfolio-airag/src/main/java/org/example/portfolioairag/presentation/api/controller/RagQueryController.java)
- [src/main/java/org/example/portfolioairag/application/service/QueryKnowledgeService.java](/Users/kjw/IdeaProjects/portfolio-airag/src/main/java/org/example/portfolioairag/application/service/QueryKnowledgeService.java)

### 왜 그렇게 했나

처음부터 외부 AI, DB, 파일 저장소를 다 연결하면 디버깅 포인트가 너무 많아진다.
그래서 먼저 계층 구조와 API 계약을 고정한 뒤, 실제 구현체는 나중에 갈아끼울 수 있게 포트 인터페이스 중심으로 잡았다.

### 왜 필요한가

- 기능을 단계적으로 붙일 수 있다.
- 테스트가 쉬워진다.
- `stub`와 `live`를 분리해서 로컬 개발과 실제 연동을 분리할 수 있다.

## 2. `stub` 모드와 `live` 모드 분리

### 무엇을 했나

- `app.rag.provider.mode=stub|live` 설정을 도입했다.
- `stub`에서는 메모리 저장소와 스텁 임베딩/응답을 사용한다.
- `live`에서는 PostgreSQL, pgvector, 실제 AI provider를 사용한다.

주요 파일:

- [src/main/resources/application.properties](/Users/kjw/IdeaProjects/portfolio-airag/src/main/resources/application.properties)
- [src/main/java/org/example/portfolioairag/infrastructure/config/RagProviderProperties.java](/Users/kjw/IdeaProjects/portfolio-airag/src/main/java/org/example/portfolioairag/infrastructure/config/RagProviderProperties.java)

### 왜 그렇게 했나

실제 AI API와 DB를 붙인 상태만 있으면
- 키가 없을 때 개발이 멈추고
- 외부 서비스 이슈가 곧바로 앱 개발 이슈가 된다.

그래서 외부 의존성 없는 개발 모드와 실제 연동 모드를 분리했다.

### 왜 필요한가

- API 키 없이도 개발 가능
- 테스트와 개발 속도 향상
- 장애 원인 분리가 쉬움

## 3. PostgreSQL + pgvector 실제 연동

### 무엇을 했나

- `documents` 테이블 기반 저장소를 PostgreSQL에 연결했다.
- `pgvector`를 사용해 벡터 검색이 가능하도록 했다.
- 스키마 자동 생성과 확장 설치를 초기화 로직에 넣었다.

주요 파일:

- [src/main/java/org/example/portfolioairag/infrastructure/adapter/postgres/PostgresDocumentRepository.java](/Users/kjw/IdeaProjects/portfolio-airag/src/main/java/org/example/portfolioairag/infrastructure/adapter/postgres/PostgresDocumentRepository.java)
- [src/main/java/org/example/portfolioairag/infrastructure/adapter/postgres/PgVectorKnowledgeSearchAdapter.java](/Users/kjw/IdeaProjects/portfolio-airag/src/main/java/org/example/portfolioairag/infrastructure/adapter/postgres/PgVectorKnowledgeSearchAdapter.java)
- [src/main/java/org/example/portfolioairag/infrastructure/config/PgVectorSchemaInitializer.java](/Users/kjw/IdeaProjects/portfolio-airag/src/main/java/org/example/portfolioairag/infrastructure/config/PgVectorSchemaInitializer.java)

### 왜 그렇게 했나

RAG의 핵심은 "질문과 유사한 문서를 빠르게 찾는 것"이다.
관계형 DB만으로는 이런 유사도 검색이 불편하므로 벡터 저장과 검색이 가능한 `pgvector`를 사용했다.

### 왜 필요한가

- 의미 기반 검색 가능
- 운영 환경에서 실제 문서 검색 기반 답변 가능
- 문서 수가 늘어날수록 단순 키워드 검색보다 효과적

## 4. OpenAI-compatible 구조 도입 후 Gemini로 전환

### 무엇을 했나

초기에는 OpenAI-compatible provider 구조를 도입했고, 이후 최종적으로 Google Gemini 기반으로 정리했다.

현재 상태:

- OpenAI는 유지 가능
- Grok 관련 설정과 예시는 제거
- Gemini를 기본 `live` provider로 전환

주요 파일:

- [src/main/java/org/example/portfolioairag/infrastructure/config/AiClientConfig.java](/Users/kjw/IdeaProjects/portfolio-airag/src/main/java/org/example/portfolioairag/infrastructure/config/AiClientConfig.java)
- [src/main/java/org/example/portfolioairag/infrastructure/adapter/gemini/GeminiEmbeddingAdapter.java](/Users/kjw/IdeaProjects/portfolio-airag/src/main/java/org/example/portfolioairag/infrastructure/adapter/gemini/GeminiEmbeddingAdapter.java)
- [src/main/java/org/example/portfolioairag/infrastructure/adapter/gemini/GeminiAnswerGenerationAdapter.java](/Users/kjw/IdeaProjects/portfolio-airag/src/main/java/org/example/portfolioairag/infrastructure/adapter/gemini/GeminiAnswerGenerationAdapter.java)

### 왜 그렇게 했나

Grok는 팀 크레딧/라이선스 문제와 API 동작 제약으로 연동 비용이 높았다.
반면 Gemini는 AI Studio 키만으로 비교적 바로 연결 가능했고, 문서 임베딩과 응답 생성 API도 분명했다.

### 왜 필요한가

- 실제 AI 응답 생성 가능
- 등록 문서 기반의 grounded answer 구성 가능
- 운영 시 Gemini API로 직접 확장 가능

## 5. Docker Compose 2서비스 구성

### 무엇을 했나

- `postgres` + `app` 2서비스로 Compose 구성
- `docker compose up --build` 한 번으로 앱과 DB가 같이 뜨게 함
- healthcheck를 추가해 기동 상태를 확인 가능하게 함

주요 파일:

- [compose.yaml](/Users/kjw/IdeaProjects/portfolio-airag/compose.yaml)
- [Dockerfile](/Users/kjw/IdeaProjects/portfolio-airag/Dockerfile)
- [.env.example](/Users/kjw/IdeaProjects/portfolio-airag/.env.example)
- [.env.openai.example](/Users/kjw/IdeaProjects/portfolio-airag/.env.openai.example)
- [.env.gemini.example](/Users/kjw/IdeaProjects/portfolio-airag/.env.gemini.example)

### 왜 그렇게 했나

로컬에서 실행 방법이 복잡하면 팀 내 공유와 재현이 어려워진다.
그래서 앱과 DB를 한 명령으로 올릴 수 있는 구성이 필요했다.

### 왜 필요한가

- 환경 재현성이 높아짐
- 온보딩이 쉬워짐
- 테스트/디버깅 반복이 빨라짐

## 6. Live E2E 검증 스크립트 추가

### 무엇을 했나

- `scripts/e2e-live.sh`를 추가했다.
- 앱 헬스 체크
- 문서 등록
- RAG 질의
- 응답 검증
까지 한 번에 수행하도록 만들었다.

### 왜 그렇게 했나

실제 운영 경로는 "앱 기동"이 아니라 "문서 등록 후 질문이 통하는가"다.
그래서 단순 서버 살아있음 체크보다 E2E 검증이 필요했다.

### 왜 필요한가

- 설정 문제 조기 발견
- API 키/DB/검색/응답 생성 전체 경로 검증
- 배포 후 점검 자동화 기반 마련

## 7. 문서 청킹 도입

### 무엇을 했나

- 긴 문서를 약 800자 단위로 분할하는 `TextChunker`를 추가했다.
- `document_chunks` 저장소와 테이블을 추가했다.
- 검색은 이제 원문 전체가 아니라 청크를 대상으로 한다.

주요 파일:

- [src/main/java/org/example/portfolioairag/application/service/TextChunker.java](/Users/kjw/IdeaProjects/portfolio-airag/src/main/java/org/example/portfolioairag/application/service/TextChunker.java)
- [src/main/java/org/example/portfolioairag/domain/model/DocumentChunk.java](/Users/kjw/IdeaProjects/portfolio-airag/src/main/java/org/example/portfolioairag/domain/model/DocumentChunk.java)
- [src/main/java/org/example/portfolioairag/infrastructure/adapter/postgres/PostgresDocumentChunkRepository.java](/Users/kjw/IdeaProjects/portfolio-airag/src/main/java/org/example/portfolioairag/infrastructure/adapter/postgres/PostgresDocumentChunkRepository.java)

### 왜 그렇게 했나

긴 문서를 통째로 임베딩하면
- 질문과 관련 없는 내용이 많이 섞이고
- 검색 정확도가 떨어진다.

청킹하면 문서 내에서 실제 관련 구간만 검색에 걸릴 수 있다.

### 왜 필요한가

- 검색 품질 향상
- 긴 문서에 대한 RAG 성능 개선
- 답변 근거 스니펫 정확도 향상

## 8. 파일 업로드 기능 추가

### 무엇을 했나

- `POST /api/v1/documents/upload` 엔드포인트를 추가했다.
- 지원 포맷:
  - `txt`
  - `md`
  - `pdf`
- PDF는 Apache PDFBox로 텍스트를 추출한다.
- 업로드된 파일도 기존 문서 등록 흐름을 그대로 탄다.

주요 파일:

- [src/main/java/org/example/portfolioairag/presentation/api/controller/DocumentUploadController.java](/Users/kjw/IdeaProjects/portfolio-airag/src/main/java/org/example/portfolioairag/presentation/api/controller/DocumentUploadController.java)
- [build.gradle](/Users/kjw/IdeaProjects/portfolio-airag/build.gradle)

### 왜 그렇게 했나

현실적인 문서 소스는 대부분 텍스트 입력이 아니라 파일이다.
직접 본문을 JSON으로 넣는 방식만으로는 실제 활용성이 낮다.

### 왜 필요한가

- 운영 문서 적재가 쉬워짐
- PDF/Markdown 기반 지식베이스 구축 가능
- 관리 UI를 만들 때도 업로드 흐름을 그대로 재사용 가능

## 9. 질의 단계별 타이밍 로그 추가

### 무엇을 했나

- 질의 경로에 단계별 성능 로그를 추가했다.
- 측정 항목:
  - 질문 임베딩 시간
  - 벡터 검색 시간
  - 답변 생성 시간
  - 전체 시간
  - 검색된 컨텍스트 개수
  - 전달된 컨텍스트 총 문자 수

주요 파일:

- [src/main/java/org/example/portfolioairag/application/service/QueryKnowledgeService.java](/Users/kjw/IdeaProjects/portfolio-airag/src/main/java/org/example/portfolioairag/application/service/QueryKnowledgeService.java)

### 왜 그렇게 했나

질의 응답이 느릴 때 DB 검색이 느린지, 임베딩이 느린지, 최종 모델 생성이 느린지 구분이 필요했다.
특히 RAG는 검색과 생성이 섞여 있기 때문에 전체 시간만 보면 병목을 잘못 판단하기 쉽다.

### 왜 필요한가

- 병목 지점 즉시 확인 가능
- `topK`, 컨텍스트 길이, 모델 응답 시간 상관관계 확인 가능
- 캐시/트리밍/비동기화 우선순위 결정 가능

## 10. Gemini 임베딩 차원 조정

### 무엇을 했나

- Gemini 임베딩 차원을 `3072`에서 `1536`으로 변경했다.
- 임베딩 정규화를 추가했다.

### 왜 그렇게 했나

`pgvector`의 `hnsw` 인덱스는 `vector` 타입 기준 2000차원 초과 컬럼에 인덱스를 만들 수 없다.
Gemini 3072차원 임베딩은 이 제한에 걸려 앱 시작 시 인덱스 생성이 실패했다.

그래서 기본 차원을 1536으로 낮췄다.

### 왜 필요한가

- HNSW 인덱스 사용 가능
- 앱 부팅 안정성 확보
- 검색 성능과 호환성 균형 유지

## 11. 스키마 불일치 방어 로직 추가

### 무엇을 했나

- 기존 DB 볼륨에 남아 있는 예전 차원(예: 1536, 3072)을 감지하도록 했다.
- 현재 설정과 스키마가 다르면 명확한 예외 메시지를 띄운다.

### 왜 그렇게 했나

벡터 차원은 나중에 바꾸더라도 기존 테이블이 자동 변환되지 않는다.
이걸 모르고 계속 요청하면 이상한 런타임 오류가 반복된다.

### 왜 필요한가

- 디버깅 시간 절감
- 운영/로컬 환경 차이 명확화
- `docker compose down -v` 같은 해결 방법을 바로 제시 가능

## API 활용 방식

현재 앱은 아래처럼 활용할 수 있다.

### 문서 등록

- `POST /api/v1/documents`
- `POST /api/v1/documents/upload`

### 문서 조회

- `GET /api/v1/documents`

### 시스템 상태 확인

- `GET /api/v1/system/overview`

### 질의

- `POST /api/v1/rag/query`

## 12. 코드 주석 정리

### 무엇을 했나

- 핵심 서비스, 설정, 저장소, 컨트롤러, 도메인 모델, 스텁 어댑터에 역할 설명과 설계 의도 주석을 추가했다.

### 왜 그렇게 했나

이 프로젝트는 계층이 명확한 대신 파일이 많고, `stub/live`, `document/document_chunk`, `provider별 어댑터`처럼 분리된 개념이 많다.
설명 없이 보면 왜 그렇게 나눴는지 바로 읽히지 않는다.

### 왜 필요한가

- 나중에 다시 볼 때 의도를 빠르게 복구 가능
- 다른 사람이 읽을 때 학습 비용 감소
- 리팩터링 시 지켜야 할 경계가 명확해짐

## 현재 구조의 장점

- `stub`와 `live` 분리로 개발과 운영 경로 분리
- 청킹 기반 검색으로 긴 문서 대응
- Docker 기반 재현 가능 환경
- Gemini 실제 연동 가능
- 파일 업로드와 텍스트 등록 모두 지원

## 현재 남아 있는 한계

- 파일 업로드 후 비동기 처리 없음
- PDF 품질은 문서 구조에 따라 달라질 수 있음
- 검색 결과 부족/근거 부족 상태를 API 필드로 명확히 구분하지는 않음
- 인증/권한 없음
- 관리자 UI 없음
- 웹 검색 fallback 없음

## 다음 단계 추천

우선순위는 아래 순서가 적절하다.

1. 전역 예외 처리 추가
   업로드 실패, AI API 오류, DB 스키마 오류를 사용자 친화적으로 반환

2. 업로드 포함 E2E 테스트 추가
   `txt/md/pdf` 각각 업로드 후 검색/질의 검증

3. 관리자 UI 추가
   문서 업로드 화면, 문서 목록 화면, 질의 화면

4. 검색 품질 개선
   score threshold, deduplication, source grouping

5. 비동기 임베딩 처리
   업로드 직후에는 `PENDING_EMBEDDING`, 완료 후 `AVAILABLE`

## 결론

현재 프로젝트는 "기본 Spring Boot 예제" 수준을 넘어서 아래를 갖춘 상태다.

- 실제 RAG API
- PostgreSQL + pgvector 검색
- Gemini 기반 응답 생성
- 문서 청킹
- 파일 업로드
- 질의 성능 타이밍 로그
- Docker 실행 환경
- E2E 검증 스크립트

즉 지금은 "작동하는 RAG 코어"가 완성된 상태이고,
다음부터는 운영성과 UX를 높이는 단계로 넘어가면 된다.
