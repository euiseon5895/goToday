"""Document chunking strategies for GoToday RAG evaluation.

Compares naive fixed-size splitting against domain-aware semantic chunking
that preserves document metadata headers and sentence overlap.
"""

from dataclasses import dataclass
import re


@dataclass(frozen=True)
class Chunk:
    chunk_id: str
    doc_id: str
    title: str
    text: str
    metadata: dict


def chunk_fixed(docs: list[dict], chunk_size: int = 180, overlap: int = 0) -> list[Chunk]:
    """Baseline: fixed-character slicing without metadata headers on trailing chunks."""
    step = max(1, chunk_size - overlap)
    chunks: list[Chunk] = []
    for doc in docs:
        full_text = f"{doc['title']} {doc['body']}"
        for idx, start in enumerate(range(0, len(full_text), step)):
            piece = full_text[start : start + chunk_size].strip()
            if not piece:
                continue
            chunks.append(
                Chunk(
                    chunk_id=f"{doc['id']}_fixed_{idx}",
                    doc_id=doc["id"],
                    title=doc["title"],
                    text=piece,
                    metadata={
                        "doc_id": doc["id"],
                        "title": doc["title"],
                        "kind": doc["kind"],
                        "category": doc["category"],
                        "region": doc["region"],
                        "content_id": doc["content_id"] if doc["content_id"] is not None else -1,
                    },
                )
            )
    return chunks


def chunk_domain_semantic(docs: list[dict], max_chars: int = 320, overlap: int = 60) -> list[Chunk]:
    """Improved: sentence-boundary chunking with metadata header anchored to every chunk."""
    chunks: list[Chunk] = []
    for doc in docs:
        header = f"[{doc['kind']} | {doc['category']} | {doc['region']} | {doc['period']}] {doc['title']}"
        sentences = [s.strip() for s in re.split(r"(?<=[.!?])\s+", doc["body"].strip()) if s.strip()]

        buf = ""
        part_idx = 0
        for sent in sentences:
            candidate = f"{buf} {sent}".strip() if buf else sent
            if len(header) + 1 + len(candidate) <= max_chars or not buf:
                buf = candidate
                continue

            chunks.append(_make_chunk(doc, header, buf, part_idx))
            part_idx += 1
            tail = buf[-overlap:].strip() if overlap > 0 else ""
            buf = f"{tail} {sent}".strip() if tail else sent

        if buf:
            chunks.append(_make_chunk(doc, header, buf, part_idx))
    return chunks


def _make_chunk(doc: dict, header: str, body_part: str, idx: int) -> Chunk:
    return Chunk(
        chunk_id=f"{doc['id']}_sem_{idx}",
        doc_id=doc["id"],
        title=doc["title"],
        text=f"{header}\n{body_part}",
        metadata={
            "doc_id": doc["id"],
            "title": doc["title"],
            "kind": doc["kind"],
            "category": doc["category"],
            "region": doc["region"],
            "period": doc["period"],
            "content_id": doc["content_id"] if doc["content_id"] is not None else -1,
        },
    )
