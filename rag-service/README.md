# GoToday RAG Service

FastAPI + ChromaDB + `intfloat/multilingual-e5-small` 기반의 GoToday 도메인 RAG 사이드카 서비스입니다.  
Spring MVC `AiChatService`에서 정형 명령(`CMD:HISTORY`, `CMD:SEARCH`, `CMD:ADD_CALENDAR`)으로 처리되지 않는 자연어 추천·정책 질의를 벡터 검색으로 응답합니다.

## 구성
- `chunker.py` — 고정 길이 분할(`chunk_fixed`) vs 문장 경계·메타데이터 헤더·Overlap 기반 도메인 청킹(`chunk_domain_semantic`)
- `rag_engine.py` — `intfloat/multilingual-e5-small`(`passage:`/`query:` 프리픽스) + ChromaDB(cosine Top-K) + Ollama(`gemma3`) 연동(오프라인 시 근거 추출 폴백)
- `app.py` — FastAPI 서버 (`GET /api/rag/health`, `POST /api/rag/query`, `POST /api/rag/reindex`)
- `eval_benchmark.py` — 한국어 질의 24건 기준 Keyword LIKE / Fixed Chunking / Domain Semantic Chunking 비교 벤치마크

## 실행 방법 (Python 3.12 권장)
```bash
uv venv .venv --python 3.12
uv pip install --python .venv/Scripts/python.exe -r requirements.txt

# 1) 검색 정확도 벤치마크 실행
.venv/Scripts/python.exe eval_benchmark.py

# 2) FastAPI 서버 실행 (기본 포트 8000)
.venv/Scripts/uvicorn.exe app:app --host 0.0.0.0 --port 8000
```
