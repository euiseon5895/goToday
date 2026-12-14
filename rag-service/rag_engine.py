"""ChromaDB + multilingual E5 embedding RAG engine for GoToday."""

from __future__ import annotations

import json
import os
import time
import urllib.error
import urllib.request
from dataclasses import dataclass
from pathlib import Path

import chromadb
from sentence_transformers import SentenceTransformer

from chunker import Chunk, chunk_domain_semantic, chunk_fixed

DEFAULT_MODEL = "intfloat/multilingual-e5-small"
DATA_PATH = Path(__file__).parent / "data" / "gotoday_docs.json"


@dataclass(frozen=True)
class RetrievedChunk:
    doc_id: str
    title: str
    score: float
    text: str
    content_id: int | None


class RagEngine:
    def __init__(
        self,
        model_name: str = DEFAULT_MODEL,
        persist_dir: str | None = None,
        collection_name: str = "gotoday_semantic",
        strategy: str = "semantic",
        embedder: SentenceTransformer | None = None,
    ) -> None:
        self.model_name = model_name
        self.strategy = strategy
        self.embedder = embedder or SentenceTransformer(model_name)
        self.uses_e5_prefix = "e5" in model_name.lower()

        if persist_dir:
            self.client = chromadb.PersistentClient(path=persist_dir)
        else:
            self.client = chromadb.EphemeralClient()

        self.collection_name = collection_name
        self.collection = self.client.get_or_create_collection(
            name=collection_name,
            metadata={"hnsw:space": "cosine"},
        )

    def _encode_passages(self, texts: list[str]) -> list[list[float]]:
        inputs = [f"passage: {t}" for t in texts] if self.uses_e5_prefix else texts
        return self.embedder.encode(inputs, normalize_embeddings=True).tolist()

    def _encode_query(self, query: str) -> list[float]:
        inp = f"query: {query}" if self.uses_e5_prefix else query
        return self.embedder.encode(inp, normalize_embeddings=True).tolist()

    def index_documents(self, docs: list[dict] | None = None) -> int:
        if docs is None:
            docs = json.loads(DATA_PATH.read_text(encoding="utf-8"))

        chunks: list[Chunk] = (
            chunk_fixed(docs) if self.strategy == "fixed" else chunk_domain_semantic(docs)
        )

        # Recreate collection cleanly so reindexing never leaves stale chunks
        self.client.delete_collection(self.collection_name)
        self.collection = self.client.get_or_create_collection(
            name=self.collection_name,
            metadata={"hnsw:space": "cosine"},
        )

        embeddings = self._encode_passages([c.text for c in chunks])
        self.collection.add(
            ids=[c.chunk_id for c in chunks],
            documents=[c.text for c in chunks],
            metadatas=[c.metadata for c in chunks],
            embeddings=embeddings,
        )
        return len(chunks)

    def retrieve(self, query: str, top_k: int = 3) -> tuple[list[RetrievedChunk], float]:
        t0 = time.perf_counter()
        q_vec = self._encode_query(query)
        res = self.collection.query(query_embeddings=[q_vec], n_results=top_k)
        elapsed_ms = (time.perf_counter() - t0) * 1000.0

        hits: list[RetrievedChunk] = []
        docs = res.get("documents", [[]])[0]
        metas = res.get("metadatas", [[]])[0]
        dists = res.get("distances", [[]])[0]

        for doc_text, meta, dist in zip(docs, metas, dists):
            cid = meta.get("content_id", -1)
            hits.append(
                RetrievedChunk(
                    doc_id=str(meta["doc_id"]),
                    title=str(meta["title"]),
                    score=round(1.0 - float(dist), 4),
                    text=doc_text,
                    content_id=int(cid) if cid is not None and int(cid) > 0 else None,
                )
            )
        return hits, round(elapsed_ms, 2)

    def query(self, question: str, top_k: int = 3, min_score: float = 0.75) -> dict:
        hits, retrieval_ms = self.retrieve(question, top_k=top_k)
        relevant = [h for h in hits if h.score >= min_score]
        if not relevant:
            return {
                "answer": "관련된 전시나 안내 정보를 찾지 못했습니다. 1:1 문의를 이용해 주세요.",
                "sources": [],
                "retrieval_ms": retrieval_ms,
                "model": self.model_name,
                "generator": "none",
            }

        context = "\n\n".join(h.text for h in relevant)
        ollama_answer = _call_ollama(question, context)
        if ollama_answer:
            answer_text = ollama_answer
            generator = os.getenv("OLLAMA_MODEL", "gemma3")
        else:
            # Grounded extractive fallback when local Ollama daemon is offline
            top = relevant[0]
            body_lines = top.text.splitlines()
            summary = body_lines[1] if len(body_lines) > 1 else top.text
            answer_text = f"[{top.title}] {summary}"
            generator = "extractive_fallback"

        return {
            "answer": answer_text,
            "sources": [
                {
                    "doc_id": h.doc_id,
                    "title": h.title,
                    "score": h.score,
                    "content_id": h.content_id,
                }
                for h in relevant
            ],
            "retrieval_ms": retrieval_ms,
            "model": self.model_name,
            "generator": generator,
        }


def _call_ollama(question: str, context: str) -> str | None:
    ollama_url = os.getenv("OLLAMA_URL", "http://localhost:11434/api/generate")
    ollama_model = os.getenv("OLLAMA_MODEL", "gemma3")
    prompt = (
        "너는 GoToday 전시·팝업 플랫폼 AI 비서야. 반드시 아래 [참고 문서]의 사실만 근거로 2~3문장으로 간결하게 한국어로 답해.\n"
        "참고 문서에 없는 내용은 추측하지 마.\n\n"
        f"[참고 문서]\n{context}\n\n"
        f"[사용자 질문]\n{question}\n"
    )
    payload = json.dumps({"model": ollama_model, "prompt": prompt, "stream": False}).encode("utf-8")
    req = urllib.request.Request(
        ollama_url,
        data=payload,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=8) as resp:
            if resp.status == 200:
                data = json.loads(resp.read().decode("utf-8"))
                return (data.get("response") or "").strip() or None
    except (urllib.error.URLError, TimeoutError, OSError, ValueError):
        return None
    return None
