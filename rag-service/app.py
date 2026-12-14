"""Minimal FastAPI server exposing GoToday's ChromaDB RAG pipeline."""

from contextlib import asynccontextmanager
from pathlib import Path
import os

from fastapi import FastAPI
from pydantic import BaseModel, Field

from rag_engine import DEFAULT_MODEL, RagEngine

engine: RagEngine | None = None
chunk_count: int = 0


@asynccontextmanager
async def lifespan(_app: FastAPI):
    global engine, chunk_count
    persist_dir = os.getenv("CHROMA_DIR", str(Path(__file__).parent / "chroma_db"))
    model_name = os.getenv("EMBEDDING_MODEL", DEFAULT_MODEL)
    engine = RagEngine(model_name=model_name, persist_dir=persist_dir)
    chunk_count = engine.index_documents()
    yield


app = FastAPI(title="GoToday RAG Service", version="1.0.0", lifespan=lifespan)


class RagQueryRequest(BaseModel):
    query: str = Field(..., min_length=1, max_length=500)
    top_k: int = Field(default=3, ge=1, le=5)


@app.get("/api/rag/health")
def health() -> dict:
    return {
        "status": "ok",
        "model": engine.model_name if engine else DEFAULT_MODEL,
        "chunks_indexed": chunk_count,
    }


@app.post("/api/rag/query")
def query_rag(req: RagQueryRequest) -> dict:
    assert engine is not None
    return engine.query(req.query.strip(), top_k=req.top_k)


@app.post("/api/rag/reindex")
def reindex() -> dict:
    global chunk_count
    assert engine is not None
    chunk_count = engine.index_documents()
    return {"status": "reindexed", "chunks_indexed": chunk_count}
