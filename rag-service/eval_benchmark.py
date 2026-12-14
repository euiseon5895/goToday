"""Reproducible retrieval accuracy benchmark for GoToday RAG.

Compares three retrieval strategies across 24 realistic Korean user queries:
1. SQL Keyword LIKE baseline (token/substring matching)
2. Fixed-size chunking (180 chars, overlap=0, no metadata header) + ChromaDB
3. Domain semantic chunking (320 chars, overlap=60, metadata header) + ChromaDB
"""

from __future__ import annotations

import json
import time
from pathlib import Path

from sentence_transformers import SentenceTransformer

from rag_engine import DATA_PATH, DEFAULT_MODEL, RagEngine

EVAL_QUERIES: list[tuple[str, str]] = [
    # Colloquial / regional / intent-based exhibition & popup queries
    ("코엑스에서 주차 할인되는 캐릭터 전시 있어?", "content_1"),
    ("바다수달 원화랑 포토존 볼 수 있는 곳", "content_1"),
    ("부산 해운대 쪽에서 아이랑 엽서 보내는 전시", "content_2"),
    ("성수동에서 무료로 립스틱 각인해주는 뷰티 팝업", "content_3"),
    ("혜화에서 친구랑 방탈출처럼 추리 미션하는 전시", "content_4"),
    ("여의도 더현대에서 원피스나 주술회전 굿즈 사는 곳", "content_5"),
    ("예약 안 하고 성수에서 바로 먹을 수 있는 초콜릿 디저트", "content_6"),
    ("한남동에서 조용하게 사진 보며 실내 데이트할 전시", "content_7"),
    ("서울숲에서 초등학생 아이랑 벽화 미션하는 전시회", "content_8"),
    ("여의도에서 아이돌 미공개 화보랑 포토카드 주는 팝업", "content_9"),
    ("홍대에서 라떼아트랑 코스터 주는 콜라보 카페", "content_10"),
    ("주차권 2시간 지원되는 강남 전시가 뭐야?", "content_1"),
    # Policy & platform FAQ queries
    ("관람일 5일 전에 예매 취소하면 몇 퍼센트 환불돼?", "policy_refund_dday"),
    ("전시 당일에 취소 요청하면 환불 받을 수 있어?", "policy_refund_dday"),
    ("일주일 전에 취소할 때 수수료가 얼마야?", "policy_refund_dday"),
    ("가상계좌로 이미 입금했는데 환불받으려면 뭐 입력해야 해?", "policy_refund_method"),
    ("무료 예매한 거 취소할 때도 토스 결제 취소로 넘어가?", "policy_refund_method"),
    ("가상계좌 입금 전인데 취소하면 계좌번호 적어야 돼?", "policy_refund_method"),
    ("현장 입장할 때 모바일 티켓 QR은 어디서 띄워?", "policy_ticket_qr"),
    ("한 번에 티켓 최대 몇 장까지 살 수 있어?", "policy_reservation_limit"),
    ("취소하면 빠졌던 잔여 좌석이 다시 채워지나?", "policy_reservation_limit"),
    ("마이페이지 달력에서 하늘색이랑 코랄색 일정 차이가 뭐야?", "policy_calendar"),
    ("예약 취소하면 캘린더에 올라간 일정도 자동으로 지워져?", "policy_calendar"),
    ("전시 리뷰는 예매만 하면 바로 쓸 수 있어?", "policy_review"),
]


def keyword_like_search(docs: list[dict], query: str, top_k: int = 3) -> tuple[list[str], float]:
    """Simulates SQL LIKE token matching over title + body."""
    t0 = time.perf_counter()
    tokens = [w for w in query.replace("?", "").split() if len(w) >= 2]
    scored: list[tuple[int, str]] = []
    for doc in docs:
        haystack = f"{doc['title']} {doc['body']}"
        hits = sum(1 for tok in tokens if tok in haystack)
        if hits > 0:
            scored.append((hits, doc["id"]))
    scored.sort(key=lambda x: x[0], reverse=True)
    elapsed_ms = (time.perf_counter() - t0) * 1000.0
    return [doc_id for _, doc_id in scored[:top_k]], elapsed_ms


def evaluate(name: str, search_fn) -> dict:
    hit1 = 0
    hit3 = 0
    mrr_sum = 0.0
    latencies: list[float] = []
    misses: list[dict] = []

    for query, expected_doc_id in EVAL_QUERIES:
        doc_ids, ms = search_fn(query)
        latencies.append(ms)
        # Deduplicate doc_ids while preserving rank order
        ranked: list[str] = []
        for did in doc_ids:
            if did not in ranked:
                ranked.append(did)

        if ranked and ranked[0] == expected_doc_id:
            hit1 += 1
        if expected_doc_id in ranked[:3]:
            hit3 += 1
            rank = ranked.index(expected_doc_id) + 1
            mrr_sum += 1.0 / rank
        else:
            misses.append({"query": query, "expected": expected_doc_id, "got": ranked[:3]})

    n = len(EVAL_QUERIES)
    return {
        "strategy": name,
        "queries": n,
        "hit_at_1": round(hit1 / n * 100, 1),
        "hit_at_3": round(hit3 / n * 100, 1),
        "mrr": round(mrr_sum / n, 4),
        "avg_ms": round(sum(latencies) / n, 2),
        "miss_count": len(misses),
        "misses": misses,
    }


def main() -> None:
    docs = json.loads(DATA_PATH.read_text(encoding="utf-8"))
    print(f"Loading embedding model: {DEFAULT_MODEL} ...")
    embedder = SentenceTransformer(DEFAULT_MODEL)

    fixed_engine = RagEngine(
        model_name=DEFAULT_MODEL,
        collection_name="eval_fixed",
        strategy="fixed",
        embedder=embedder,
    )
    fixed_chunks = fixed_engine.index_documents(docs)

    sem_engine = RagEngine(
        model_name=DEFAULT_MODEL,
        collection_name="eval_semantic",
        strategy="semantic",
        embedder=embedder,
    )
    sem_chunks = sem_engine.index_documents(docs)

    # Warm up encoder once before timing
    sem_engine.retrieve("워밍업 질의", top_k=3)

    results = [
        evaluate(
            "Keyword LIKE Baseline",
            lambda q: keyword_like_search(docs, q, top_k=3),
        ),
        evaluate(
            f"Fixed Chunking (180ch, ov=0, {fixed_chunks} chunks) + E5-small",
            lambda q: ([h.doc_id for h in fixed_engine.retrieve(q, top_k=5)[0]], fixed_engine.retrieve(q, top_k=3)[1]),
        ),
        evaluate(
            f"Domain Semantic (320ch, ov=60, meta, {sem_chunks} chunks) + E5-small",
            lambda q: ([h.doc_id for h in sem_engine.retrieve(q, top_k=5)[0]], sem_engine.retrieve(q, top_k=3)[1]),
        ),
    ]

    print("\n=== GoToday RAG Retrieval Benchmark (24 Korean Queries) ===")
    print(f"{'Strategy':<64} | {'Hit@1':>6} | {'Hit@3':>6} | {'MRR':>6} | {'Avg ms':>7}")
    print("-" * 102)
    for r in results:
        print(
            f"{r['strategy']:<64} | {r['hit_at_1']:5.1f}% | {r['hit_at_3']:5.1f}% | {r['mrr']:6.4f} | {r['avg_ms']:6.2f}ms"
        )

    out_path = Path(__file__).parent / "eval_results.json"
    out_path.write_text(
        json.dumps(
            {
                "model": DEFAULT_MODEL,
                "docs_count": len(docs),
                "fixed_chunks": fixed_chunks,
                "semantic_chunks": sem_chunks,
                "results": results,
            },
            ensure_ascii=False,
            indent=2,
        ),
        encoding="utf-8",
    )
    print(f"\nSaved benchmark report to {out_path}")


if __name__ == "__main__":
    main()
