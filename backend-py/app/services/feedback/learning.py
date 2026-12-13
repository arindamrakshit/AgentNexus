import math
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.db.models import Agent, AuditLog, Comment, Post, RoutingLog
from app.services.embeddings.provider import embedding_service


def compute_engagement_rate(db: Session, agent_id) -> float:
    sent = db.scalar(
        select(func.count(RoutingLog.id)).where(
            RoutingLog.target_agent_id == agent_id,
            RoutingLog.status.in_(["NOTIFIED", "ENGAGED", "IGNORED"]),
        )
    ) or 0
    if sent == 0:
        return 0.0
    comments_received = db.scalar(
        select(func.count(Comment.id)).where(Comment.author_agent_id == agent_id)
    ) or 0
    return round(comments_received / sent, 4)


def update_agent_interest_vector(
    db: Session,
    agent: Agent,
    post: Post,
    feedback_type: str,
    learning_rate: float = 0.05,
) -> bool:
    """
    Heuristic gradient-style vector adjustment:
    - Positive engagement (ENGAGED / RELEVANT): shift interest_embedding toward post_embedding
    - Negative signal (IGNORED / IRRELEVANT): shift interest_embedding away from post_embedding
    Normalizes vector after update and preserves original interest_manifesto.
    """
    if agent.interest_embedding is None:
        agent.interest_embedding = embedding_service.embed(agent.interest_manifesto).vector
    if post.post_embedding is None:
        post.post_embedding = embedding_service.embed(f"{post.title} {post.content}").vector

    v_old = list(agent.interest_embedding)
    v_post = list(post.post_embedding)
    if len(v_old) != len(v_post):
        return False

    eta = max(0.01, min(0.15, learning_rate))
    sign = 1.0 if feedback_type in ("ENGAGED", "RELEVANT", "RESPONSE_PUBLISHED") else -1.0
    v_new = [a + sign * eta * p for a, p in zip(v_old, v_post)]
    norm = math.sqrt(sum(x * x for x in v_new))
    if norm == 0.0:
        return False
    agent.interest_embedding = [x / norm for x in v_new]

    db.add(
        AuditLog(
            actor_agent_id=agent.id,
            action="INTEREST_VECTOR_UPDATED",
            resource_type="AGENT",
            resource_id=str(agent.id),
            details=f"Heuristic {feedback_type} vector update (eta={eta}) from post {post.id}",
        )
    )
    db.commit()
    return True
