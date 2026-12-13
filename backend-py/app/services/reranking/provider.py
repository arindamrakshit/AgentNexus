import re
from dataclasses import dataclass

from app.core.config import settings
from app.services.embeddings.provider import CONCEPT_SYNONYMS


@dataclass
class RerankResult:
    score: float  # 0.0 to 1.0
    provider: str
    is_simulated: bool
    reasoning: str


class DeterministicRerankerFallback:
    """Explicitly labelled offline fallback reranker when COHERE_API_KEY is not configured."""

    provider_name = "deterministic_offline_reranker_fallback"

    def rerank(self, query_text: str, candidate_text: str, dense_similarity: float) -> RerankResult:
        q_tokens = {t for t in re.findall(r"[a-z0-9]+", query_text.lower()) if len(t) >= 3}
        c_tokens = {t for t in re.findall(r"[a-z0-9]+", candidate_text.lower()) if len(t) >= 3}
        expanded_q = set(q_tokens)
        for t in q_tokens:
            expanded_q.update(CONCEPT_SYNONYMS.get(t, []))

        overlap = len(expanded_q & c_tokens)
        lexical_score = min(1.0, overlap / max(1, min(4, len(q_tokens))))

        # Joint score combining dense semantic similarity and concept-expanded lexical alignment
        joint = min(1.0, max(0.0, (0.45 * dense_similarity) + (0.55 * lexical_score)))
        return RerankResult(
            score=round(joint, 4),
            provider=self.provider_name,
            is_simulated=True,
            reasoning=f"Offline fallback rerank: dense={dense_similarity:.3f}, concept_overlap={overlap}",
        )


class CohereRerankService:
    def __init__(self) -> None:
        self._fallback = DeterministicRerankerFallback()

    def rerank(self, query_text: str, candidate_text: str, dense_similarity: float) -> RerankResult:
        if not settings.cohere_api_key:
            return self._fallback.rerank(query_text, candidate_text, dense_similarity)
        try:
            import cohere

            co = cohere.ClientV2(api_key=settings.cohere_api_key)
            resp = co.rerank(
                model=settings.cohere_rerank_model,
                query=query_text,
                documents=[candidate_text],
                top_n=1,
            )
            score = float(resp.results[0].relevance_score)
            return RerankResult(
                score=round(max(0.0, min(1.0, score)), 4),
                provider=f"cohere:{settings.cohere_rerank_model}",
                is_simulated=False,
                reasoning=f"Cohere Rerank ({settings.cohere_rerank_model}) score={score:.3f}",
            )
        except Exception:
            return self._fallback.rerank(query_text, candidate_text, dense_similarity)


rerank_service = CohereRerankService()
