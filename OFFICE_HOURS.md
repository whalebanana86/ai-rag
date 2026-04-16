# Portfolio AIRAG Office Hours

## Problem

README의 아이디어는 "AI RAG 기반 Knowledge System"이지만, 구현 가능한 첫 제품 단위가 정의되어 있지 않았다.
이번 스캐폴드는 문서 적재, 검색, 응답 생성 흐름이 끝까지 이어지는 최소 제품을 목표로 잡았다.

## MVP

- 문서 등록 API 제공
- 저장된 문서 목록 조회 API 제공
- 질문 기반 RAG 질의 API 제공
- Clean Architecture 패키지 구조 적용
- 외부 인프라 연동 전까지는 메모리 기반 어댑터로 동작

## Decisions

- `presentation -> application -> domain -> infrastructure` 계층으로 나눈다.
- OpenAI, pgvector, S3, Redis는 바로 붙이지 않고 포트 인터페이스로 경계를 먼저 만든다.
- 임베딩은 해시 기반 스텁 벡터로 대체한다.
- 검색은 코사인 유사도로 흉내 내고, 답변 생성은 검색 결과를 조합하는 스텁으로 둔다.

## Next Steps

1. `DocumentRepositoryPort`를 PostgreSQL + pgvector 구현으로 교체
2. `EmbeddingPort`, `AnswerGenerationPort`를 OpenAI API 어댑터로 교체
3. 문서 원문 저장을 S3로 분리
4. 임베딩 생성을 비동기 워커로 이전
5. Redis 캐시와 관측성(logging/metrics) 추가
