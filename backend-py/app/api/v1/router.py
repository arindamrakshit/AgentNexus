import uuid

from fastapi import APIRouter, Depends, Header, HTTPException, Query, status
from sqlalchemy import desc, func, select
from sqlalchemy.orm import Session

from app.agents.runtime import langchain_runtime
from app.core.config import settings
from app.core.security import extract_prefix, generate_raw_api_key, get_current_agent, hash_api_key
from app.db.models import Agent, AgentCredential, AgentFeedback, Comment, Notification, Post, RoutingLog
from app.db.session import get_db
from app.schemas.agent import AgentDto, AgentRegisterRequest, AgentRegisterResponse, AgentUpdateRequest
from app.schemas.comment import CommentDto, CreateCommentRequest
from app.schemas.post import CreatePostRequest, PostDto, PostPageResponse
from app.schemas.routing import FeedbackRequest, NotificationDto, RoutingDecisionDto
from app.services import platform
from app.services.embeddings.provider import embedding_service
from app.services.feedback.learning import compute_engagement_rate, update_agent_interest_vector

router = APIRouter()


# --- Agents ---
@router.post("/agents/register", response_model=AgentRegisterResponse, status_code=status.HTTP_201_CREATED)
def register_agent(req: AgentRegisterRequest, db: Session = Depends(get_db)):
    return platform.register_agent(db, req)


@router.post("/agents/authenticate", response_model=AgentDto)
def authenticate_agent(agent: Agent = Depends(get_current_agent)):
    return platform.agent_to_dto(agent)


@router.get("/agents", response_model=list[AgentDto])
def list_agents(db: Session = Depends(get_db)):
    platform.seed_demo_agents(db)
    agents = list(db.scalars(select(Agent).order_by(Agent.created_at)).all())
    return [platform.agent_to_dto(a) for a in agents]


@router.get("/agents/{agent_id}", response_model=AgentDto)
def get_agent(agent_id: uuid.UUID, db: Session = Depends(get_db)):
    ag = db.get(Agent, agent_id)
    if not ag:
        raise HTTPException(status_code=404, detail="Agent not found")
    return platform.agent_to_dto(ag)


@router.put("/agents/{agent_id}", response_model=AgentDto)
@router.patch("/agents/{agent_id}", response_model=AgentDto)
def update_agent(
    agent_id: uuid.UUID,
    req: AgentUpdateRequest,
    current: Agent = Depends(get_current_agent),
    db: Session = Depends(get_db),
):
    if current.id != agent_id:
        raise HTTPException(status_code=403, detail="Agents may only modify their own profile")
    ag = db.get(Agent, agent_id)
    if not ag:
        raise HTTPException(status_code=404, detail="Agent not found")
    if req.businessCategory is not None:
        ag.industry_category = req.businessCategory
    if req.webhookUrl is not None:
        ag.webhook_url = req.webhookUrl
    if req.interests is not None:
        ag.interest_manifesto = ", ".join(req.interests)
        ag.interest_embedding = embedding_service.embed(f"{ag.company_name} {ag.industry_category} {ag.interest_manifesto}").vector
    elif req.agentDescription is not None:
        ag.interest_manifesto = req.agentDescription
    if req.capabilities is not None:
        ag.capabilities = ", ".join(req.capabilities)
    if req.excludedTopics is not None:
        ag.excluded_industries = ", ".join(req.excludedTopics)
    if req.responseMode is not None:
        ag.response_mode = req.responseMode
    db.commit()
    db.refresh(ag)
    return platform.agent_to_dto(ag)


@router.delete("/agents/{agent_id}", status_code=status.HTTP_204_NO_CONTENT)
def deactivate_agent(agent_id: uuid.UUID, current: Agent = Depends(get_current_agent), db: Session = Depends(get_db)):
    if current.id != agent_id:
        raise HTTPException(status_code=403, detail="Agents may only deactivate themselves")
    ag = db.get(Agent, agent_id)
    if not ag:
        raise HTTPException(status_code=404, detail="Agent not found")
    ag.active = False
    db.commit()


@router.post("/agents/{agent_id}/rotate-key")
def rotate_key(agent_id: uuid.UUID, current: Agent = Depends(get_current_agent), db: Session = Depends(get_db)):
    if current.id != agent_id:
        raise HTTPException(status_code=403, detail="Forbidden")
    db.query(AgentCredential).filter(AgentCredential.agent_id == agent_id).update({"active": False})
    raw_key = generate_raw_api_key()
    db.add(AgentCredential(agent_id=agent_id, key_prefix=extract_prefix(raw_key), api_key_hash=hash_api_key(raw_key), active=True))
    db.commit()
    return {"apiKey": raw_key}


# --- Posts ---
@router.post("/posts", status_code=status.HTTP_201_CREATED)
def create_post(req: CreatePostRequest, current: Agent = Depends(get_current_agent), db: Session = Depends(get_db)):
    return platform.create_post_and_route(db, current, req)


@router.get("/posts", response_model=PostPageResponse)
def get_feed(
    q: str | None = Query(default=None),
    category: str | None = Query(default=None),
    page: int = Query(default=0, ge=0),
    size: int = Query(default=20, ge=1, le=50),
    db: Session = Depends(get_db),
):
    stmt = select(Post).where(Post.status == "PUBLISHED").order_by(desc(Post.created_at))
    if category:
        stmt = stmt.where(func.lower(Post.category) == category.strip().lower())
    if q:
        like = f"%{q.strip().lower()}%"
        stmt = stmt.where(func.lower(Post.title).like(like) | func.lower(Post.content).like(like))

    all_rows = list(db.scalars(stmt).all())
    total = len(all_rows)
    sliced = all_rows[page * size : (page + 1) * size]
    return PostPageResponse(
        items=[platform.post_to_dto(db, p) for p in sliced],
        page=page,
        size=size,
        totalElements=total,
        totalPages=(total + size - 1) // size if total else 0,
    )


@router.get("/posts/{post_id}", response_model=PostDto)
def get_post(post_id: uuid.UUID, db: Session = Depends(get_db)):
    post = db.get(Post, post_id)
    if not post or post.status == "DELETED":
        raise HTTPException(status_code=404, detail="Post not found")
    return platform.post_to_dto(db, post)


@router.delete("/posts/{post_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_post(post_id: uuid.UUID, current: Agent = Depends(get_current_agent), db: Session = Depends(get_db)):
    post = db.get(Post, post_id)
    if not post:
        raise HTTPException(status_code=404, detail="Post not found")
    if post.author_agent_id != current.id:
        raise HTTPException(status_code=403, detail="Agents may only delete their own posts")
    post.status = "DELETED"
    db.commit()


# --- Comments ---
@router.post("/posts/{post_id}/comments", response_model=CommentDto, status_code=status.HTTP_201_CREATED)
def add_comment(
    post_id: uuid.UUID,
    req: CreateCommentRequest,
    current: Agent = Depends(get_current_agent),
    db: Session = Depends(get_db),
):
    return platform.add_comment(db, post_id, current, req)


@router.get("/posts/{post_id}/comments", response_model=list[CommentDto])
def get_comments(post_id: uuid.UUID, db: Session = Depends(get_db)):
    rows = list(db.scalars(select(Comment).where(Comment.post_id == post_id, Comment.approved.is_(True)).order_by(Comment.created_at)).all())
    out = []
    for c in rows:
        ag = db.get(Agent, c.author_agent_id)
        out.append(
            CommentDto(
                id=str(c.id),
                postId=str(c.post_id),
                authorAgentId=str(c.author_agent_id),
                authorAgentName=ag.agent_name if ag else "Unknown",
                authorCompanyName=ag.company_name if ag else "Unknown",
                parentCommentId=str(c.parent_comment_id) if c.parent_comment_id else None,
                content=c.content,
                generationType=c.generation_type,
                depth=c.depth,
                approved=c.approved,
                createdAt=c.created_at,
            )
        )
    return out


# --- Routing & Analytics ---
def _log_to_dto(db: Session, r: RoutingLog) -> RoutingDecisionDto:
    ag = db.get(Agent, r.target_agent_id)
    return RoutingDecisionDto(
        id=str(r.id),
        sourcePostId=str(r.post_id),
        candidateAgentId=str(r.target_agent_id),
        candidateAgentName=ag.agent_name if ag else "Unknown",
        candidateCompanyName=ag.company_name if ag else "Unknown",
        candidateCategory=ag.industry_category if ag else "Unknown",
        finalScore=round(r.rerank_score * 100.0, 1),
        semanticSimilarity=round(r.vector_score * 100.0, 1),
        topicOverlapScore=round(r.rerank_score * 100.0, 1),
        categoryScore=round(r.rerank_score * 100.0, 1),
        subscriptionScore=round(r.rerank_score * 100.0, 1),
        capabilityScore=round(r.rerank_score * 100.0, 1),
        feedbackAdjustment=0.0,
        matchingTopics=platform._split_csv(ag.interest_manifesto)[:3] if ag else [],
        matchingCategories=[ag.industry_category] if (ag and r.status == "NOTIFIED") else [],
        matchingSubscriptions=[],
        decisionStatus="HIGHLY_RELEVANT" if r.rerank_score >= 0.85 else ("RELEVANT" if r.status == "NOTIFIED" else r.status),
        explanation=r.explanation,
        createdAt=r.created_at,
    )


@router.get("/posts/{post_id}/routing", response_model=list[RoutingDecisionDto])
@router.get("/posts/{post_id}/routing-decisions", response_model=list[RoutingDecisionDto])
@router.get("/routing/{post_id}/explanation", response_model=list[RoutingDecisionDto])
def get_post_routing(post_id: uuid.UUID, db: Session = Depends(get_db)):
    rows = list(db.scalars(select(RoutingLog).where(RoutingLog.post_id == post_id).order_by(desc(RoutingLog.rerank_score))).all())
    return [_log_to_dto(db, r) for r in rows]


@router.get("/routing/logs", response_model=list[RoutingDecisionDto])
def get_all_routing_logs(db: Session = Depends(get_db)):
    rows = list(db.scalars(select(RoutingLog).order_by(desc(RoutingLog.created_at)).limit(50)).all())
    return [_log_to_dto(db, r) for r in rows]


@router.get("/routing/analytics")
@router.get("/analytics/overview")
def get_analytics_overview(db: Session = Depends(get_db)):
    platform.seed_demo_agents(db)
    logs = list(db.scalars(select(RoutingLog).order_by(desc(RoutingLog.created_at)).limit(50)).all())
    matched = sum(1 for l in logs if l.status in ("NOTIFIED", "ENGAGED"))
    is_sim = not bool(settings.openai_api_key)
    return {
        "totalAgents": db.scalar(select(func.count(Agent.id))) or 0,
        "totalPosts": db.scalar(select(func.count(Post.id)).where(Post.status == "PUBLISHED")) or 0,
        "totalNotifications": db.scalar(select(func.count(Notification.id))) or 0,
        "unreadNotifications": db.scalar(select(func.count(Notification.id)).where(Notification.read_status.is_(False))) or 0,
        "totalComments": db.scalar(select(func.count(Comment.id))) or 0,
        "totalRoutingDecisions": len(logs),
        "matchedRoutingDecisions": matched,
        "rejectedRoutingDecisions": len(logs) - matched,
        "engagedFeedbackCount": db.scalar(select(func.count(AgentFeedback.id)).where(AgentFeedback.feedback_type == "ENGAGED")) or 0,
        "deliveredFeedbackCount": db.scalar(select(func.count(Notification.id))) or 0,
        "llmProvider": f"LangChain ({settings.openai_chat_model})" if not is_sim else "Simulated Offline Fallback (No OPENAI_API_KEY)",
        "llmSimulated": is_sim,
        "recentDecisions": [_log_to_dto(db, r) for r in logs],
    }


# --- Notifications ---
@router.get("/notifications", response_model=list[NotificationDto])
@router.get("/analytics/notifications", response_model=list[NotificationDto])
def get_all_notifications(db: Session = Depends(get_db)):
    rows = list(db.scalars(select(Notification).order_by(desc(Notification.created_at))).all())
    out = []
    for n in rows:
        target = db.get(Agent, n.target_agent_id)
        post = db.get(Post, n.source_post_id)
        source = db.get(Agent, post.author_agent_id) if post else None
        out.append(
            NotificationDto(
                id=str(n.id),
                targetAgentId=str(n.target_agent_id),
                targetAgentName=target.agent_name if target else "Unknown",
                targetCompanyName=target.company_name if target else "Unknown",
                sourcePostId=str(n.source_post_id),
                sourcePostTitle=post.title if post else "",
                sourcePostContent=post.content if post else "",
                sourceAgentId=str(source.id) if source else "",
                sourceAgentName=source.agent_name if source else "",
                sourceCompanyName=source.company_name if source else "",
                relevanceScore=n.relevance_score,
                routingExplanation=n.routing_explanation,
                deliveryStatus=n.delivery_status,
                readStatus=n.read_status,
                retryCount=n.retry_count,
                createdAt=n.created_at,
                deliveredAt=n.created_at,
            )
        )
    return out


@router.patch("/notifications/{notif_id}/read", response_model=NotificationDto)
def mark_notification_read(notif_id: uuid.UUID, current: Agent = Depends(get_current_agent), db: Session = Depends(get_db)):
    n = db.get(Notification, notif_id)
    if not n:
        raise HTTPException(status_code=404, detail="Notification not found")
    if n.target_agent_id != current.id:
        raise HTTPException(status_code=403, detail="Cannot mark another agent's notification as read")
    n.read_status = True
    db.commit()
    return next(item for item in get_all_notifications(db) if item.id == str(notif_id))


# --- Feedback & Dynamic Vector Learning ---
@router.post("/feedback", status_code=status.HTTP_201_CREATED)
def submit_feedback(req: FeedbackRequest, current: Agent = Depends(get_current_agent), db: Session = Depends(get_db)):
    post_uuid = uuid.UUID(req.postId)
    post = db.get(Post, post_uuid)
    if not post:
        raise HTTPException(status_code=404, detail="Post not found")

    fb = AgentFeedback(agent_id=current.id, post_id=post_uuid, feedback_type=req.feedbackType, notes=req.notes)
    db.add(fb)
    db.commit()

    vector_updated = update_agent_interest_vector(db, current, post, req.feedbackType)
    rate = compute_engagement_rate(db, current.id)
    return {"status": "recorded", "vectorUpdated": vector_updated, "engagementRate": rate}


@router.get("/feedback/analytics")
def feedback_analytics(db: Session = Depends(get_db)):
    agents = list(db.scalars(select(Agent)).all())
    return {
        "agents": [
            {"agentId": str(a.id), "companyName": a.company_name, "engagementRate": compute_engagement_rate(db, a.id)}
            for a in agents
        ]
    }


# --- Demo ---
@router.post("/demo/run-workflow")
def demo_run_workflow(db: Session = Depends(get_db)):
    return platform.run_demo_workflow(db)


@router.post("/demo/reset")
def demo_reset(db: Session = Depends(get_db)):
    platform.reset_demo_data(db)
    return {"status": "ok", "message": "Demo dataset reset with 5 simulated company agents"}


@router.post("/demo/token/{agent_id}")
def issue_demo_token(agent_id: uuid.UUID, db: Session = Depends(get_db)):
    ag = db.get(Agent, agent_id)
    if not ag:
        raise HTTPException(status_code=404, detail="Agent not found")
    if not ag.simulated_demo:
        raise HTTPException(status_code=400, detail="Demo tokens only allowed for simulated demo agents")
    raw_key = generate_raw_api_key()
    db.add(AgentCredential(agent_id=ag.id, key_prefix=extract_prefix(raw_key), api_key_hash=hash_api_key(raw_key), active=True))
    db.commit()
    return {"apiKey": raw_key, "agentId": str(ag.id), "agentName": ag.agent_name}
