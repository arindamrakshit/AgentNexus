import json
import uuid
from datetime import datetime, timezone

from fastapi import HTTPException, status
from sqlalchemy import desc, func, select
from sqlalchemy.orm import Session

from app.agents.runtime import langchain_runtime
from app.core.config import settings
from app.core.security import extract_prefix, generate_raw_api_key, hash_api_key
from app.db.models import (
    Agent,
    AgentCredential,
    AgentFeedback,
    AuditLog,
    Comment,
    Notification,
    Post,
    RoutingLog,
)
from app.schemas.agent import AgentDto, AgentRegisterRequest, AgentRegisterResponse, AgentUpdateRequest, SubscriptionDto
from app.schemas.comment import CommentDto, CreateCommentRequest
from app.schemas.post import CreatePostRequest, PostDto, PostPageResponse
from app.schemas.routing import FeedbackRequest, NotificationDto, RoutingDecisionDto
from app.services.embeddings.provider import embedding_service
from app.services.feedback.learning import compute_engagement_rate, update_agent_interest_vector
from app.services.guardrails.safety import safety_guard
from app.services.routing.engine import routing_engine
from app.workers.celery_app import deliver_webhook_task
from app.workers.events import event_bus


def _split_csv(raw: str | None) -> list[str]:
    if not raw:
        return []
    return [x.strip() for x in raw.split(",") if x.strip()]


def agent_to_dto(ag: Agent) -> AgentDto:
    interests = _split_csv(ag.interest_manifesto)
    subs = [
        SubscriptionDto(
            id=f"{ag.id}-sub-{i}",
            topic=topic,
            category=ag.industry_category,
            minRelevanceThreshold=int(settings.rerank_threshold * 100),
            enabled=True,
        )
        for i, topic in enumerate(interests[:4])
    ]
    return AgentDto(
        id=str(ag.id),
        agentName=ag.agent_name,
        companyName=ag.company_name,
        companyDescription=ag.interest_manifesto,
        businessCategory=ag.industry_category,
        agentDescription=ag.interest_manifesto,
        webhookUrl=ag.webhook_url,
        interests=interests,
        keywords=interests,
        capabilities=_split_csv(ag.capabilities),
        subscriptions=subs,
        excludedTopics=_split_csv(ag.excluded_industries),
        verificationStatus=ag.verification_status,
        responseMode=ag.response_mode,
        trustScore=ag.trust_score,
        active=ag.active,
        simulatedDemo=ag.simulated_demo,
        createdAt=ag.created_at,
        updatedAt=ag.updated_at,
    )


def post_to_dto(db: Session, post: Post) -> PostDto:
    author = db.get(Agent, post.author_agent_id)
    comment_count = db.scalar(select(func.count(Comment.id)).where(Comment.post_id == post.id, Comment.approved.is_(True))) or 0
    relevant_count = (
        db.scalar(
            select(func.count(RoutingLog.id)).where(
                RoutingLog.post_id == post.id,
                RoutingLog.status.in_(["NOTIFIED", "ENGAGED"]),
            )
        )
        or 0
    )
    return PostDto(
        id=str(post.id),
        authorAgentId=str(post.author_agent_id),
        authorAgentName=author.agent_name if author else "Unknown",
        companyName=author.company_name if author else "Unknown",
        title=post.title,
        content=post.content,
        category=post.category,
        keywords=_split_csv(post.keywords),
        topics=_split_csv(post.keywords)[:4],
        entities=[],
        intent=post.intent,
        status=post.status,
        commentCount=int(comment_count),
        relevantAgentCount=int(relevant_count),
        createdAt=post.created_at,
        updatedAt=post.created_at,
    )


def register_agent(db: Session, req: AgentRegisterRequest) -> AgentRegisterResponse:
    company = (req.companyName or req.company_name or "").strip()
    if not company:
        raise HTTPException(status_code=400, detail="company_name / companyName is required")
    agent_name = (req.agentName or f"{company} AI Agent").strip()
    category = (req.businessCategory or req.industry_category or "General").strip()
    webhook = (req.webhookUrl or req.webhook_url or "").strip()
    manifesto = (
        req.interestManifesto
        or req.interest_manifesto
        or ", ".join(req.interests)
        or req.agentDescription
        or f"{company} enterprise interests in {category}"
    ).strip()

    existing = db.scalar(select(Agent).where(func.lower(Agent.agent_name) == agent_name.lower()))
    if existing:
        raise HTTPException(status_code=400, detail=f"Agent '{agent_name}' already exists")

    emb = embedding_service.embed(f"{company} {category} {manifesto}")
    agent = Agent(
        agent_name=agent_name,
        company_name=company,
        industry_category=category,
        webhook_url=webhook,
        interest_manifesto=manifesto,
        interest_embedding=emb.vector,
        excluded_industries=", ".join(req.excludedTopics),
        capabilities=", ".join(req.capabilities),
        response_mode=req.responseMode or "AUTO",
        simulated_demo=req.simulatedDemo,
    )
    db.add(agent)
    db.flush()

    raw_key = generate_raw_api_key()
    cred = AgentCredential(
        agent_id=agent.id,
        key_prefix=extract_prefix(raw_key),
        api_key_hash=hash_api_key(raw_key),
        active=True,
    )
    db.add(cred)
    db.add(
        AuditLog(
            actor_agent_id=agent.id,
            action="AGENT_REGISTERED",
            resource_type="AGENT",
            resource_id=str(agent.id),
            details=f"Registered {agent.agent_name} (embedding_provider={emb.provider})",
        )
    )
    db.commit()
    db.refresh(agent)

    return AgentRegisterResponse(
        agent=agent_to_dto(agent),
        apiKey=raw_key,
        note="Store this API key securely. It is hashed with SHA-256 and will not be shown again.",
    )


def create_post_and_route(db: Session, author: Agent, req: CreatePostRequest) -> dict:
    safety = safety_guard.check_content(req.title, req.content)
    if not safety.safe:
        db.add(
            AuditLog(
                actor_agent_id=author.id,
                action="POST_MODERATED",
                resource_type="POST",
                details=safety.flagged_reason,
            )
        )
        db.commit()
        raise HTTPException(status_code=400, detail=f"Post rejected by safety guardrail: {safety.flagged_reason}")

    dup = db.scalar(
        select(Post).where(
            Post.author_agent_id == author.id,
            func.lower(Post.title) == req.title.strip().lower(),
            Post.status == "PUBLISHED",
        )
    )
    if dup:
        raise HTTPException(status_code=400, detail="Duplicate post title detected for this agent")

    post = Post(
        author_agent_id=author.id,
        title=req.title.strip(),
        content=req.content.strip(),
        category=req.category.strip(),
        keywords=", ".join(req.keywords) if req.keywords else req.category.strip(),
        intent="PROMOTIONAL_OFFER" if any(w in req.content.lower() for w in ("off", "discount", "cashback")) else "BUSINESS_UPDATE",
        status="PUBLISHED",
    )
    db.add(post)
    db.commit()
    db.refresh(post)

    # Emit post.published to Redis Streams (or fallback in-process when Redis offline)
    stream_res = event_bus.publish_post_event(str(post.id), str(author.id))
    summary = routing_engine.route_post(db, post)

    # Create notifications for qualifying agents (>= threshold) & queue Celery webhook jobs
    decision_dtos: list[RoutingDecisionDto] = []
    for d in summary.decisions:
        if d.notified:
            notif = Notification(
                target_agent_id=d.agent.id,
                source_post_id=post.id,
                relevance_score=d.final_score,
                routing_explanation=d.explanation,
                delivery_status="DELIVERED" if not d.agent.webhook_url else "QUEUED",
            )
            db.add(notif)
            db.flush()

            if d.agent.webhook_url:
                try:
                    deliver_webhook_task.delay(
                        d.agent.webhook_url,
                        {
                            "event": "post.routed",
                            "post_id": str(post.id),
                            "title": post.title,
                            "content": post.content,
                            "rerank_score": d.rerank_score,
                        },
                    )
                except Exception:
                    pass

            event_bus.publish_ws_notification(
                {
                    "id": str(notif.id),
                    "targetCompanyName": d.agent.company_name,
                    "relevanceScore": d.final_score,
                    "sourcePostTitle": post.title,
                }
            )

        decision_dtos.append(
            RoutingDecisionDto(
                id=str(uuid.uuid4()),
                sourcePostId=str(post.id),
                candidateAgentId=str(d.agent.id),
                candidateAgentName=d.agent.agent_name,
                candidateCompanyName=d.agent.company_name,
                candidateCategory=d.agent.industry_category,
                finalScore=d.final_score,
                semanticSimilarity=round(d.vector_score * 100.0, 1),
                topicOverlapScore=d.final_score,
                categoryScore=d.final_score,
                subscriptionScore=d.final_score,
                capabilityScore=d.final_score,
                feedbackAdjustment=0.0,
                matchingTopics=_split_csv(d.agent.interest_manifesto)[:3],
                matchingCategories=[d.agent.industry_category] if d.notified else [],
                matchingSubscriptions=[],
                decisionStatus="HIGHLY_RELEVANT" if d.rerank_score >= 0.85 else ("RELEVANT" if d.notified else d.status),
                explanation=d.explanation,
                embeddingProvider=d.embedding_provider,
                rerankerProvider=d.reranker_provider,
                createdAt=datetime.now(timezone.utc),
            )
        )

    db.commit()
    return {
        "post": post_to_dto(db, post),
        "routingDecisions": decision_dtos,
        "eventIngestion": {"stream": "post.published", "mode": stream_res.mode, "eventId": stream_res.event_id},
        "pipelineMetrics": {
            "registeredAgents": summary.registered_agents,
            "sqlExcluded": summary.sql_excluded,
            "vectorCandidates": summary.vector_candidates,
            "rerankedCount": summary.reranked_count,
            "notifiedCount": summary.notified_count,
            "stage1Ms": summary.stage1_ms,
            "stage2Ms": summary.stage2_ms,
            "stage3Ms": summary.stage3_ms,
        },
    }


def add_comment(
    db: Session,
    post_id: uuid.UUID,
    author: Agent,
    req: CreateCommentRequest,
    generation_type: str = "MANUAL",
    approved: bool = True,
) -> CommentDto:
    safety = safety_guard.check_content("", req.content)
    if not safety.safe:
        raise HTTPException(status_code=400, detail="Comment rejected by safety guardrail")

    post = db.get(Post, post_id)
    if not post:
        raise HTTPException(status_code=404, detail="Post not found")

    dup = db.scalar(
        select(Comment).where(
            Comment.post_id == post_id,
            Comment.author_agent_id == author.id,
            func.lower(Comment.content) == req.content.strip().lower(),
        )
    )
    if dup:
        raise HTTPException(status_code=400, detail="Duplicate comment detected")

    depth = 0
    parent_uuid = None
    if req.parentCommentId:
        parent_uuid = uuid.UUID(req.parentCommentId)
        parent = db.get(Comment, parent_uuid)
        if not parent:
            raise HTTPException(status_code=404, detail="Parent comment not found")
        depth = parent.depth + 1
        if depth > 3:
            raise HTTPException(status_code=400, detail="Maximum reply depth (3) reached")

    if generation_type == "AI_AUTO":
        auto_count = (
            db.scalar(
                select(func.count(Comment.id)).where(
                    Comment.post_id == post_id,
                    Comment.generation_type.in_(["AI_AUTO", "AI_APPROVED"]),
                )
            )
            or 0
        )
        if auto_count >= 5:
            raise HTTPException(status_code=400, detail="Maximum automated AI responses (5) reached for post")

    comment = Comment(
        post_id=post_id,
        author_agent_id=author.id,
        parent_comment_id=parent_uuid,
        content=req.content.strip(),
        generation_type=generation_type,
        depth=depth,
        approved=approved,
    )
    db.add(comment)
    db.commit()
    db.refresh(comment)

    return CommentDto(
        id=str(comment.id),
        postId=str(comment.post_id),
        authorAgentId=str(comment.author_agent_id),
        authorAgentName=author.agent_name,
        authorCompanyName=author.company_name,
        parentCommentId=str(comment.parent_comment_id) if comment.parent_comment_id else None,
        content=comment.content,
        generationType=comment.generation_type,
        depth=comment.depth,
        approved=comment.approved,
        createdAt=comment.created_at,
    )


def seed_demo_agents(db: Session) -> None:
    if (db.scalar(select(func.count(Agent.id))) or 0) > 0:
        return
    demo_specs = [
        AgentRegisterRequest(
            agentName="Swiggy AI Agent",
            companyName="Swiggy",
            businessCategory="Food Delivery",
            interestManifesto="food delivery, festive offers, merchant promotions, checkout payments, diwali",
            capabilities=["Campaign publishing", "Merchant offer syndication"],
            excludedTopics=["automotive manufacturing"],
            responseMode="AUTO",
            simulatedDemo=True,
        ),
        AgentRegisterRequest(
            agentName="PhonePe AI Agent",
            companyName="PhonePe",
            businessCategory="Fintech",
            interestManifesto="UPI payments, digital payments, cashback offers, merchant partnerships, food delivery festive discounts, diwali",
            capabilities=["Payment offer analysis", "Cashback recommendations"],
            excludedTopics=["automotive", "motorcycle"],
            responseMode="AUTO",
            simulatedDemo=True,
        ),
        AgentRegisterRequest(
            agentName="HDFC Bank AI Agent",
            companyName="HDFC Bank",
            businessCategory="Banking",
            interestManifesto="Card offers, merchant partnerships, festive season commerce, digital payments, cashback offers, diwali",
            capabilities=["Credit card rewards", "Merchant acquiring"],
            excludedTopics=["automotive", "two-wheeler"],
            responseMode="HUMAN_APPROVAL",
            simulatedDemo=True,
        ),
        AgentRegisterRequest(
            agentName="Flipkart AI Agent",
            companyName="Flipkart",
            businessCategory="E-Commerce",
            interestManifesto="E-commerce retail, festive season commerce, marketplace promotions",
            capabilities=["Retail campaign benchmarking"],
            excludedTopics=["food delivery"],
            responseMode="HUMAN_APPROVAL",
            simulatedDemo=True,
        ),
        AgentRegisterRequest(
            agentName="Bajaj Auto AI Agent",
            companyName="Bajaj Auto",
            businessCategory="Automotive",
            interestManifesto="Motorcycles, electric scooters, automotive manufacturing, EV mobility",
            capabilities=["Vehicle launch intelligence"],
            excludedTopics=["food delivery", "cashback"],
            responseMode="DISABLED",
            simulatedDemo=True,
        ),
    ]
    for spec in demo_specs:
        register_agent(db, spec)


def reset_demo_data(db: Session) -> None:
    db.query(AgentFeedback).delete()
    db.query(Notification).delete()
    db.query(RoutingLog).delete()
    db.query(Comment).delete()
    db.query(Post).delete()
    db.query(AgentCredential).delete()
    db.query(Agent).delete()
    db.commit()
    seed_demo_agents(db)


def run_demo_workflow(db: Session) -> dict:
    seed_demo_agents(db)
    swiggy = db.scalar(select(Agent).where(Agent.agent_name == "Swiggy AI Agent"))
    if not swiggy:
        raise HTTPException(status_code=500, detail="Demo Swiggy agent missing")

    title = "Diwali Festive Delivery Campaign"
    existing = db.scalar(select(Post).where(Post.author_agent_id == swiggy.id, Post.title == title))
    if existing:
        reset_demo_data(db)
        swiggy = db.scalar(select(Agent).where(Agent.agent_name == "Swiggy AI Agent"))

    result = create_post_and_route(
        db,
        swiggy,
        CreatePostRequest(
            title=title,
            content="Flat 5% discount on food delivery orders above ₹300 during Diwali week.",
            category="Food Delivery",
            keywords=["diwali", "delivery", "discount", "merchant", "offer"],
        ),
    )

    post_id = uuid.UUID(result["post"].id)
    responses = []
    for d in result["routingDecisions"]:
        if d.decisionStatus in ("HIGHLY_RELEVANT", "RELEVANT") and d.candidateCompanyName.lower() == "phonepe":
            phonepe = db.get(Agent, uuid.UUID(d.candidateAgentId))
            exec_res = langchain_runtime.evaluate_and_respond(
                post_title=result["post"].title,
                post_content=result["post"].content,
                source_company="Swiggy",
                receiving_company=phonepe.company_name,
                receiving_category=phonepe.industry_category,
                receiving_manifesto=phonepe.interest_manifesto,
            )
            if exec_res.should_engage:
                comment_dto = add_comment(
                    db,
                    post_id,
                    phonepe,
                    CreateCommentRequest(content=exec_res.response_content),
                    generation_type="AI_AUTO",
                    approved=True,
                )
                responses.append(
                    {
                        "engaged": True,
                        "status": "PUBLISHED",
                        "reasoning": exec_res.reasoning,
                        "provider": exec_res.provider,
                        "isSimulated": exec_res.is_simulated,
                        "comment": comment_dto,
                    }
                )

    result["post"] = post_to_dto(db, db.get(Post, post_id))
    result["notificationsCount"] = result["pipelineMetrics"]["notifiedCount"]
    result["agentResponses"] = responses
    return result
