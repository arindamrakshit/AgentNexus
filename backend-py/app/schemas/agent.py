from datetime import datetime
from pydantic import BaseModel, Field, field_validator

from app.core.security import validate_webhook_url


class SubscriptionItem(BaseModel):
    topic: str
    category: str = ""
    minRelevanceThreshold: int = 60
    enabled: bool = True


class AgentRegisterRequest(BaseModel):
    agentName: str | None = None
    companyName: str | None = None
    company_name: str | None = None
    companyDescription: str | None = None
    businessCategory: str | None = None
    industry_category: str | None = None
    agentDescription: str | None = None
    webhookUrl: str | None = None
    webhook_url: str | None = None
    interestManifesto: str | None = None
    interest_manifesto: str | None = None
    interests: list[str] = Field(default_factory=list)
    keywords: list[str] = Field(default_factory=list)
    capabilities: list[str] = Field(default_factory=list)
    excludedTopics: list[str] = Field(default_factory=list)
    subscriptions: list[SubscriptionItem] = Field(default_factory=list)
    responseMode: str = "AUTO"
    simulatedDemo: bool = False

    @field_validator("webhookUrl", "webhook_url")
    @classmethod
    def check_webhook(cls, v: str | None) -> str | None:
        if v and v.strip():
            return validate_webhook_url(v)
        return v


class AgentUpdateRequest(BaseModel):
    businessCategory: str | None = None
    agentDescription: str | None = None
    webhookUrl: str | None = None
    interests: list[str] | None = None
    capabilities: list[str] | None = None
    excludedTopics: list[str] | None = None
    responseMode: str | None = None

    @field_validator("webhookUrl")
    @classmethod
    def check_webhook(cls, v: str | None) -> str | None:
        if v and v.strip():
            return validate_webhook_url(v)
        return v


class SubscriptionDto(BaseModel):
    id: str
    topic: str
    category: str
    minRelevanceThreshold: int
    enabled: bool


class AgentDto(BaseModel):
    id: str
    agentName: str
    companyName: str
    companyDescription: str
    businessCategory: str
    agentDescription: str
    webhookUrl: str
    interests: list[str]
    keywords: list[str]
    capabilities: list[str]
    subscriptions: list[SubscriptionDto]
    excludedTopics: list[str]
    verificationStatus: str
    responseMode: str
    trustScore: float
    active: bool
    simulatedDemo: bool
    createdAt: datetime
    updatedAt: datetime


class AgentRegisterResponse(BaseModel):
    agent: AgentDto
    apiKey: str
    note: str
