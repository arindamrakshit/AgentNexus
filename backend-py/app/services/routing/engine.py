import time
from dataclasses import dataclass
from sqlalchemy import select, text
from sqlalchemy.orm import Session

from app.core.config import settings
from app.db.models import Agent, Post, RoutingLog
from app.services.embeddings.provider import cosine_similarity, embedding_service
from app.services.reranking.provider import rerank_service


@dataclass
class CandidateScore:
    agent: Agent
    vector_score: float
    rerank_score: float
    final_score: float
    notified: bool
    status: str
    explanation: str
    embedding_provider: str
    reranker_provider: str


@dataclass
class RoutingPipelineSummary:
    post_id: str
    registered_agents: int
    sql_excluded: int
    vector_candidates: int
    reranked_count: int
    notified_count: int
    stage1_ms: float
    stage2_ms: float
    stage3_ms: float
    decisions: list[CandidateScore]


class ThreeStageRoutingEngine:
    def route_post(self, db: Session, post: Post, top_k: int = 50) -> RoutingPipelineSummary:
        all_agents = list(db.scalars(select(Agent)).all())
        registered_count = len(all_agents)

        # STAGE 1: SQL Metadata Filtering (active, != author, industry exclusion)
        t1 = time.perf_counter()
        post_text_lower = f"{post.title} {post.content} {post.category}".lower()
        sql_candidates = list(
            db.scalars(
                select(Agent).where(
                    Agent.active.is_(True),
                    Agent.id != post.author_agent_id,
                )
            ).all()
        )
        eligible: list[Agent] = []
        excluded_agents: list[tuple[Agent, str]] = []
        for ag in sql_candidates:
            blocked = [b.strip().lower() for b in (ag.excluded_industries or "").split(",") if b.strip()]
            matched_block = next((b for b in blocked if b in post_text_lower), None)
            if matched_block:
                excluded_agents.append((ag, f"Excluded by industry/topic guardrail ('{matched_block}')"))
            else:
                eligible.append(ag)
        stage1_ms = (time.perf_counter() - t1) * 1000.0

        # STAGE 2: Dense Vector ANN Retrieval (pgvector HNSW Top-K=50 when PostgreSQL, cosine fallback in unit tests)
        t2 = time.perf_counter()
        emb_res = embedding_service.embed(f"{post.title} {post.content} {post.category}")
        post.post_embedding = emb_res.vector

        scored_vectors: list[tuple[Agent, float]] = []
        dialect_name = db.bind.dialect.name if db.bind else "sqlite"
        if dialect_name == "postgresql" and eligible:
            eligible_ids = [str(a.id) for a in eligible]
            rows = db.execute(
                text(
                    "SELECT id, 1 - (interest_embedding <=> CAST(:vec AS vector)) AS sim "
                    "FROM agents "
                    "WHERE id = ANY(CAST(:ids AS uuid[])) AND interest_embedding IS NOT NULL "
                    "ORDER BY interest_embedding <=> CAST(:vec AS vector) "
                    "LIMIT :k"
                ),
                {"vec": str(emb_res.vector), "ids": eligible_ids, "k": top_k},
            ).fetchall()
            agent_map = {str(a.id): a for a in eligible}
            for row in rows:
                ag = agent_map.get(str(row[0]))
                if ag:
                    scored_vectors.append((ag, max(0.0, min(1.0, float(row[1])))))
        else:
            for ag in eligible:
                ag_vec = list(ag.interest_embedding) if ag.interest_embedding is not None else embedding_service.embed(ag.interest_manifesto).vector
                sim = cosine_similarity(emb_res.vector, ag_vec)
                scored_vectors.append((ag, sim))
            scored_vectors.sort(key=lambda x: x[1], reverse=True)
            scored_vectors = scored_vectors[:top_k]
        stage2_ms = (time.perf_counter() - t2) * 1000.0

        # STAGE 3: Reranking + Threshold Filtering (>= 0.75)
        t3 = time.perf_counter()
        decisions: list[CandidateScore] = []
        notified_count = 0
        query_text = f"{post.title}. {post.content} (Category: {post.category})"

        for ag, vec_sim in scored_vectors:
            candidate_text = f"{ag.company_name} ({ag.industry_category}): {ag.interest_manifesto}. Capabilities: {ag.capabilities}"
            rr = rerank_service.rerank(query_text, candidate_text, vec_sim)
            qualifies = rr.score >= settings.rerank_threshold
            status_label = "NOTIFIED" if qualifies else "BELOW_THRESHOLD"
            if qualifies:
                notified_count += 1
                explanation = (
                    f"{ag.company_name} was selected (rerank={rr.score:.2f} >= {settings.rerank_threshold:.2f}, "
                    f"dense_sim={vec_sim:.2f}) because its registered interests in {ag.industry_category} align with '{post.title}'."
                )
            else:
                explanation = (
                    f"{ag.company_name} was not notified (rerank={rr.score:.2f} < {settings.rerank_threshold:.2f}, "
                    f"dense_sim={vec_sim:.2f}): insufficient alignment with '{post.title}'."
                )

            db.add(
                RoutingLog(
                    post_id=post.id,
                    target_agent_id=ag.id,
                    vector_score=round(vec_sim, 4),
                    rerank_score=round(rr.score, 4),
                    status=status_label,
                    explanation=explanation,
                )
            )
            decisions.append(
                CandidateScore(
                    agent=ag,
                    vector_score=round(vec_sim, 4),
                    rerank_score=round(rr.score, 4),
                    final_score=round(rr.score * 100.0, 1),
                    notified=qualifies,
                    status=status_label,
                    explanation=explanation,
                    embedding_provider=emb_res.provider,
                    reranker_provider=rr.provider,
                )
            )

        for ag, reason in excluded_agents:
            db.add(
                RoutingLog(
                    post_id=post.id,
                    target_agent_id=ag.id,
                    vector_score=0.0,
                    rerank_score=0.0,
                    status="EXCLUDED",
                    explanation=reason,
                )
            )
            decisions.append(
                CandidateScore(
                    agent=ag,
                    vector_score=0.0,
                    rerank_score=0.0,
                    final_score=0.0,
                    notified=False,
                    status="EXCLUDED",
                    explanation=reason,
                    embedding_provider=emb_res.provider,
                    reranker_provider="sql_metadata_guardrail",
                )
            )

        stage3_ms = (time.perf_counter() - t3) * 1000.0
        db.commit()

        return RoutingPipelineSummary(
            post_id=str(post.id),
            registered_agents=registered_count,
            sql_excluded=len(excluded_agents) + 1,  # +1 for author
            vector_candidates=len(scored_vectors),
            reranked_count=len(scored_vectors),
            notified_count=notified_count,
            stage1_ms=round(stage1_ms, 2),
            stage2_ms=round(stage2_ms, 2),
            stage3_ms=round(stage3_ms, 2),
            decisions=decisions,
        )


routing_engine = ThreeStageRoutingEngine()
