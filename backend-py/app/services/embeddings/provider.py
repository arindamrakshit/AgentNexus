import hashlib
import math
import re
from dataclasses import dataclass

from app.core.config import settings

EMBEDDING_DIM = 1536

CONCEPT_SYNONYMS: dict[str, list[str]] = {
    "diwali": ["festival", "festive", "seasonal", "promotion", "retail", "commerce"],
    "delivery": ["food", "commerce", "merchant", "checkout", "order", "ecommerce", "retail"],
    "deliveries": ["delivery", "food", "commerce", "merchant", "checkout", "order"],
    "discount": ["offer", "cashback", "promotion", "deal", "merchant", "savings"],
    "off": ["discount", "offer", "cashback", "promotion", "deal", "savings"],
    "offer": ["discount", "cashback", "promotion", "deal", "merchant", "payment"],
    "upi": ["payment", "digital", "fintech", "cashback", "checkout", "merchant", "banking"],
    "payment": ["upi", "digital", "fintech", "cashback", "card", "banking", "merchant"],
    "payments": ["payment", "upi", "digital", "fintech", "cashback", "card", "banking"],
    "cashback": ["offer", "discount", "upi", "payment", "rewards", "fintech", "card"],
    "merchant": ["commerce", "retail", "payment", "partnership", "checkout", "offer"],
    "bank": ["banking", "fintech", "card", "payment", "credit", "rewards", "finance"],
    "banking": ["bank", "fintech", "card", "payment", "credit", "finance"],
    "card": ["credit", "debit", "banking", "payment", "rewards", "offer", "cashback"],
    "ecommerce": ["retail", "commerce", "shopping", "checkout", "delivery", "marketplace"],
    "automotive": ["vehicle", "motorcycle", "scooter", "ev", "mobility", "auto"],
    "motorcycle": ["automotive", "vehicle", "bike", "mobility", "auto"],
    "scooter": ["automotive", "vehicle", "ev", "mobility", "auto"],
}


@dataclass
class EmbeddingResult:
    vector: list[float]
    provider: str
    is_simulated: bool


def cosine_similarity(a: list[float], b: list[float]) -> float:
    if not a or not b or len(a) != len(b):
        return 0.0
    dot = sum(x * y for x, y in zip(a, b))
    na = math.sqrt(sum(x * x for x in a))
    nb = math.sqrt(sum(y * y for y in b))
    if na == 0.0 or nb == 0.0:
        return 0.0
    return max(0.0, min(1.0, dot / (na * nb)))


class DeterministicOfflineEmbeddingFallback:
    """Explicitly labelled offline 1536-dim fallback used only when OPENAI_API_KEY is absent."""

    provider_name = "deterministic_offline_fallback"

    def embed(self, text: str) -> EmbeddingResult:
        vec = [0.0] * EMBEDDING_DIM
        tokens = re.findall(r"[a-z0-9]+", (text or "").lower())
        for tok in tokens:
            if len(tok) < 2:
                continue
            self._add_token(vec, tok, 1.0)
            for syn in CONCEPT_SYNONYMS.get(tok, []):
                self._add_token(vec, syn, 0.55)
        norm = math.sqrt(sum(v * v for v in vec))
        if norm > 0.0:
            vec = [v / norm for v in vec]
        return EmbeddingResult(vector=vec, provider=self.provider_name, is_simulated=True)

    @staticmethod
    def _add_token(vec: list[float], token: str, weight: float) -> None:
        h1 = int.from_bytes(hashlib.sha256(token.encode()).digest()[:4], "big") % EMBEDDING_DIM
        h2 = int.from_bytes(hashlib.sha256(f"{token}_bi".encode()).digest()[:4], "big") % EMBEDDING_DIM
        vec[h1] += weight
        vec[h2] += weight * 0.5


class OpenAIEmbeddingService:
    def __init__(self) -> None:
        self._fallback = DeterministicOfflineEmbeddingFallback()

    def embed(self, text: str) -> EmbeddingResult:
        if not settings.openai_api_key:
            return self._fallback.embed(text)
        try:
            from openai import OpenAI

            client = OpenAI(api_key=settings.openai_api_key)
            resp = client.embeddings.create(
                model=settings.openai_embedding_model,
                input=text,
            )
            vector = list(resp.data[0].embedding)
            return EmbeddingResult(
                vector=vector,
                provider=f"openai:{settings.openai_embedding_model}",
                is_simulated=False,
            )
        except Exception:
            return self._fallback.embed(text)


embedding_service = OpenAIEmbeddingService()
