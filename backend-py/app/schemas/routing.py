from datetime import datetime
from pydantic import BaseModel


class RoutingDecisionDto(BaseModel):
    id: str
    sourcePostId: str
    candidateAgentId: str
    candidateAgentName: str
    candidateCompanyName: str
    candidateCategory: str
    finalScore: float
    semanticSimilarity: float
    topicOverlapScore: float
    categoryScore: float
    subscriptionScore: float
    capabilityScore: float
    feedbackAdjustment: float
    matchingTopics: list[str]
    matchingCategories: list[str]
    matchingSubscriptions: list[str]
    decisionStatus: str
    explanation: str
    embeddingProvider: str = "deterministic_offline_fallback"
    rerankerProvider: str = "deterministic_offline_fallback"
    createdAt: datetime


class NotificationDto(BaseModel):
    id: str
    targetAgentId: str
    targetAgentName: str
    targetCompanyName: str
    sourcePostId: str
    sourcePostTitle: str
    sourcePostContent: str
    sourceAgentId: str
    sourceAgentName: str
    sourceCompanyName: str
    relevanceScore: float
    routingExplanation: str
    deliveryStatus: str
    readStatus: bool
    retryCount: int
    createdAt: datetime
    deliveredAt: datetime | None


class FeedbackRequest(BaseModel):
    postId: str
    notificationId: str | None = None
    feedbackType: str
    notes: str | None = None
